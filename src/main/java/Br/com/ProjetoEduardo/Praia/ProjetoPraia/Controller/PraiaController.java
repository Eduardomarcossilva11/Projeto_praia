package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Controller;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Dto.PraiaCompletaResponse;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia.Praia;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Repository.PontoTuristicoRepository;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Repository.PraiaRepositorio;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Service.ApiExternaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/praias")
public class PraiaController {

    private final PraiaRepositorio repository;
    private final ApiExternaService apiExternaService;
    private final PontoTuristicoRepository pontoTuristicoRepository;

    public PraiaController(PraiaRepositorio repository,
                           ApiExternaService apiExternaService,
                           PontoTuristicoRepository pontoTuristicoRepository) {
        this.repository = repository;
        this.apiExternaService = apiExternaService;
        this.pontoTuristicoRepository = pontoTuristicoRepository;
    }

    @PostMapping
    public Praia cadastrar(@RequestBody Praia praia) {
        return repository.save(praia);
    }

    @GetMapping
    public List<Praia> listar() {
        return repository.findAll();
    }

    @GetMapping("/busca")
    public List<Praia> buscarPorNome(@RequestParam String nome) {
        return repository.findByNomeContainingIgnoreCase(nome);
    }

    @GetMapping("/cidade")
    public List<Praia> buscarPorCidade(@RequestParam String cidade) {
        return repository.findByCidadeContainingIgnoreCase(cidade);
    }

    // ✅ DETALHES COMPLETOS (praia + fotos google + pontos turísticos)
    // Ex: /praias/completo?nome=gonzaga
    @CrossOrigin(origins = "http://localhost:3000")
    @GetMapping("/completo")
    public PraiaCompletaResponse dadosCompletos(@RequestParam String nome) {

        var praias = repository.findByNomeContainingIgnoreCase(nome);

        PraiaCompletaResponse response = new PraiaCompletaResponse();

        if (praias == null || praias.isEmpty()) {
            return response;
        }

        var praia = praias.get(0);

        // fotos + location (Wikimedia agora)
        String fotos = apiExternaService.buscarFotos(
                praia.getNome(),
                praia.getCidade(),
                praia.getEstado()
        );

        // pontos turísticos (banco)
        var pontos = pontoTuristicoRepository.findByPraiaId(praia.getId());

        response.setPraia(List.of(praia));
        response.setFotos(fotos);
        response.setPontosTuristicos(pontos);

        return response;
    }
}