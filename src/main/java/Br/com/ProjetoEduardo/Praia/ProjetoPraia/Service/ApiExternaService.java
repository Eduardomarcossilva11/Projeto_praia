package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.text.Normalizer;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ApiExternaService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    private static final int LIMITE = 12;
    private static final String UA = "ProjetoPraia/1.0 (contato: voce@exemplo.com)";

    // cache de fotos+mapa por praia
    private static final long CACHE_TTL_MS = Duration.ofHours(6).toMillis();
    private static final Map<String, CacheEntry> CACHE = new ConcurrentHashMap<>();

    private static class CacheEntry {
        final long createdAt;
        final String json;
        CacheEntry(long createdAt, String json) { this.createdAt = createdAt; this.json = json; }
    }

    private static final String[] BEACH_WORDS = {
            "praia","beach","sea","ocean","coast","shore","sand","waves","bay"
    };
    private static final String[] BLOCKED = {
            "road","street","truck","construction",
            "harbor","port","navy","military",
            "airport","power","pole","bridge",
            "building","downtown","avenue"
    };
    private static final String[] PERSON_CATS_BLOCK = {
            "portrait","portraits","self-portrait","self portraits","selfie","selfies",
            "people","persons","men","women","humans","faces",
            "photographs of people","portraits of"
    };

    public String buscarFotos(String praia, String cidade, String estado) {
        try {
            String p = safe(praia);
            String c = safe(cidade);
            String uf = safe(estado);

            String cacheKey = normalizar(p) + "|" + normalizar(c) + "|" + normalizar(uf);

            CacheEntry ce = CACHE.get(cacheKey);
            if (ce != null && (System.currentTimeMillis() - ce.createdAt) < CACHE_TTL_MS) {
                return ce.json;
            }

            // ✅ 1) MAPA primeiro (Nominatim -> Wikipedia)
            ObjectNode location = buscarCoordenadas(p, c, uf);

            // ✅ 2) FOTOS
            ArrayNode results = mapper.createArrayNode();

            for (String q : montarBuscas(p, c)) {
                ArrayNode candidatos = buscarImagensCommons(q, 80);
                filtrarEDeduplicar(results, candidatos, true);
                if (results.size() >= LIMITE) break;
            }

            if (results.size() == 0) {
                for (String q : montarBuscasFallback(p, c)) {
                    ArrayNode candidatos = buscarImagensCommons(q, 80);
                    filtrarEDeduplicar(results, candidatos, false);
                    if (results.size() >= LIMITE) break;
                }
            }

            ObjectNode payload = mapper.createObjectNode();
            payload.put("title", p);

            // ✅ agora manda location de verdade
            if (location != null && !location.isEmpty()) payload.set("location", location);
            else payload.putNull("location");

            payload.set("results", results);
            payload.put("status", (results.size() > 0 || (location != null && !location.isEmpty())) ? "OK" : "NO_PLACE");

            String json = mapper.writeValueAsString(payload);
            CACHE.put(cacheKey, new CacheEntry(System.currentTimeMillis(), json));
            return json;

        } catch (Exception e) {
            return "{\"status\":\"ERROR\",\"title\":\"\",\"location\":null,\"results\":[]}";
        }
    }

    // =========================
    // ✅ MAPA (lat/lng)
    // =========================

    private ObjectNode buscarCoordenadas(String praia, String cidade, String estado) {
        // 1) tenta OSM Nominatim (melhor pra coordenadas)
        ObjectNode osm = buscarCoordenadasNominatim(praia, cidade, estado);
        if (osm != null && !osm.isEmpty()) return osm;

        // 2) fallback Wikipedia (às vezes tem)
        ObjectNode wiki = buscarCoordenadasWikipedia(praia, cidade, estado);
        if (wiki != null && !wiki.isEmpty()) return wiki;

        return mapper.createObjectNode();
    }

    private ObjectNode buscarCoordenadasNominatim(String praia, String cidade, String estado) {
        // Nominatim exige User-Agent / contact
        List<String> consultas = new ArrayList<>();
        if (!praia.isBlank() && !cidade.isBlank())
            consultas.add(praia + ", " + cidade + ", " + estado + ", Brasil");
        if (!praia.isBlank())
            consultas.add("Praia de " + praia + ", " + cidade + ", " + estado + ", Brasil");
        if (!cidade.isBlank())
            consultas.add(cidade + ", " + estado + ", Brasil");

        for (String q : consultas) {
            try {
                String url = UriComponentsBuilder
                        .fromUriString("https://nominatim.openstreetmap.org/search")
                        .queryParam("format", "json")
                        .queryParam("limit", "1")
                        .queryParam("q", q)
                        .build()
                        .toUriString();

                JsonNode arr = getJson(url);
                if (arr.isArray() && arr.size() > 0) {
                    JsonNode first = arr.get(0);
                    double lat = first.path("lat").asDouble(Double.NaN);
                    double lon = first.path("lon").asDouble(Double.NaN);

                    // Nominatim às vezes devolve string
                    if (Double.isNaN(lat)) lat = Double.parseDouble(first.path("lat").asText("NaN"));
                    if (Double.isNaN(lon)) lon = Double.parseDouble(first.path("lon").asText("NaN"));

                    if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                        ObjectNode loc = mapper.createObjectNode();
                        loc.put("lat", lat);
                        loc.put("lng", lon);
                        return loc;
                    }
                }
            } catch (Exception ignored) {}
        }
        return mapper.createObjectNode();
    }

    private ObjectNode buscarCoordenadasWikipedia(String nomePraia, String cidade, String estado) {
        List<String> titles = new ArrayList<>();
        if (!nomePraia.isBlank()) titles.add("Praia de " + nomePraia);
        if (!nomePraia.isBlank()) titles.add(nomePraia);
        if (!nomePraia.isBlank() && !cidade.isBlank()) titles.add(nomePraia + " (" + cidade + ")");
        if (!cidade.isBlank()) titles.add(cidade);

        for (String t : titles) {
            try {
                String url = UriComponentsBuilder.fromUriString("https://pt.wikipedia.org/w/api.php")
                        .queryParam("action", "query")
                        .queryParam("format", "json")
                        .queryParam("origin", "*")
                        .queryParam("prop", "coordinates")
                        .queryParam("titles", t)
                        .queryParam("colimit", "1")
                        .build()
                        .toUriString();

                JsonNode root = getJson(url);
                JsonNode pages = root.path("query").path("pages");
                Iterator<Map.Entry<String, JsonNode>> it = pages.fields();

                while (it.hasNext()) {
                    JsonNode page = it.next().getValue();
                    JsonNode coords = page.path("coordinates");
                    if (coords.isArray() && coords.size() > 0) {
                        JsonNode c0 = coords.get(0);
                        double lat = c0.path("lat").asDouble(Double.NaN);
                        double lon = c0.path("lon").asDouble(Double.NaN);

                        if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                            ObjectNode loc = mapper.createObjectNode();
                            loc.put("lat", lat);
                            loc.put("lng", lon);
                            return loc;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return mapper.createObjectNode();
    }

    // =========================
    // ✅ BUSCAS (fotos)
    // =========================

    private List<String> montarBuscas(String praia, String cidade) {
        return List.of(
                "\"" + praia + "\" beach Brazil",
                "\"" + praia + "\" praia",
                praia + " beach",
                praia + " coastline",
                praia + " ocean",
                cidade + " beach Brazil",
                cidade + " coast Brazil"
        );
    }

    private List<String> montarBuscasFallback(String praia, String cidade) {
        return List.of(
                "\"" + praia + "\" Brazil",
                praia + " " + cidade,
                cidade + " Brazil sea",
                cidade + " Brazil coast",
                cidade + " litoral Brazil"
        );
    }

    private ArrayNode buscarImagensCommons(String query, int limit) {
        ArrayNode out = mapper.createArrayNode();

        try {
            String url = UriComponentsBuilder
                    .fromUriString("https://commons.wikimedia.org/w/api.php")
                    .queryParam("action", "query")
                    .queryParam("format", "json")
                    .queryParam("origin", "*")
                    .queryParam("generator", "search")
                    .queryParam("gsrsearch", query)
                    .queryParam("gsrnamespace", "6")
                    .queryParam("gsrlimit", String.valueOf(Math.min(limit, 50)))
                    .queryParam("gsrwhat", "text")
                    .queryParam("prop", "imageinfo|categories")
                    .queryParam("cllimit", "50")
                    .queryParam("iiprop", "url|extmetadata")
                    .queryParam("iiurlwidth", "1400")
                    .build()
                    .toUriString();

            JsonNode root = getJson(url);
            JsonNode pages = root.path("query").path("pages");
            if (pages.isMissingNode() || !pages.fields().hasNext()) return out;

            pages.fields().forEachRemaining(entry -> {
                JsonNode page = entry.getValue();

                JsonNode imageinfo = page.path("imageinfo");
                if (!imageinfo.isArray() || imageinfo.isEmpty()) return;

                JsonNode info0 = imageinfo.get(0);

                String imgUrl = info0.path("thumburl").asText("");
                if (imgUrl.isBlank()) imgUrl = info0.path("url").asText("");
                if (imgUrl.isBlank()) return;

                String title = page.path("title").asText("");
                String desc = extrairDescricao(info0.path("extmetadata"), title);

                String catsText = "";
                JsonNode cats = page.path("categories");
                if (cats.isArray()) {
                    StringBuilder sb = new StringBuilder();
                    for (JsonNode cat : cats) {
                        String ct = cat.path("title").asText("");
                        if (!ct.isBlank()) sb.append(ct).append(" ");
                    }
                    catsText = sb.toString().trim();
                }

                ObjectNode obj = mapper.createObjectNode();
                obj.put("id", title);
                obj.put("alt_description", desc);

                ObjectNode urls = mapper.createObjectNode();
                urls.put("regular", imgUrl);
                urls.put("small", imgUrl);
                obj.set("urls", urls);

                ObjectNode meta = mapper.createObjectNode();
                meta.put("catsText", catsText);
                obj.set("_meta", meta);

                out.add(obj);
            });

        } catch (Exception ignored) {}

        return out;
    }

    private void filtrarEDeduplicar(ArrayNode destino, ArrayNode candidatos, boolean exigirPraia) {
        Set<String> locais = new HashSet<>();
        destino.forEach(j -> locais.add(j.path("urls").path("regular").asText("")));

        for (JsonNode foto : candidatos) {
            if (destino.size() >= LIMITE) break;

            String url = foto.path("urls").path("regular").asText("");
            if (url.isBlank()) continue;

            if (locais.contains(url)) continue;

            String idTxt = normalizar(foto.path("id").asText(""));
            String altTxt = normalizar(foto.path("alt_description").asText(""));
            String catsTxt = normalizar(foto.path("_meta").path("catsText").asText(""));

            String texto = (idTxt + " " + altTxt + " " + catsTxt).trim();

            if (contem(texto, BLOCKED)) continue;
            if (contem(catsTxt, PERSON_CATS_BLOCK)) continue;

            boolean parecePraia = contem(texto, BEACH_WORDS);
            if (exigirPraia && !parecePraia) continue;

            destino.add(foto);
            locais.add(url);
        }
    }

    // =========================
    // helpers
    // =========================

    private boolean contem(String txt, String[] lista) {
        for (String s : lista) if (txt.contains(s)) return true;
        return false;
    }

    private JsonNode getJson(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("User-Agent", UA);

        ResponseEntity<String> resp = restTemplate.exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );

        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            return mapper.createObjectNode();
        }

        try {
            return mapper.readTree(resp.getBody());
        } catch (Exception e) {
            return mapper.createObjectNode();
        }
    }

    private String extrairDescricao(JsonNode extmetadata, String fallbackTitle) {
        try {
            if (extmetadata != null && !extmetadata.isMissingNode()) {
                String raw = extmetadata.path("ImageDescription").path("value").asText("");
                if (raw == null || raw.isBlank()) raw = extmetadata.path("ObjectName").path("value").asText("");

                String txt = (raw == null ? "" : raw)
                        .replaceAll("<[^>]*>", " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .trim();

                if (!txt.isBlank()) return cortar(txt, 160);
            }
        } catch (Exception ignored) {}

        String t = fallbackTitle == null ? "" : fallbackTitle;
        t = t.replace("File:", "").replace('_', ' ').trim();
        return t.isBlank() ? "Foto" : cortar(t, 160);
    }

    private String cortar(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() <= max) return s;
        return s.substring(0, max - 3).trim() + "...";
    }

    private String normalizar(String s) {
        if (s == null) return "";
        s = s.trim().toLowerCase(Locale.ROOT);
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = s.replace('_', ' ');
        return s;
    }

    private String safe(String s) {
        return (s == null ? "" : s).trim();
    }
}
