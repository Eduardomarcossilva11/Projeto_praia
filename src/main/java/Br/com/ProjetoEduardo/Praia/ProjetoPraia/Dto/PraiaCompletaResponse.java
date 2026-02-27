package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Dto;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia.Praia;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.PontoTuristico.PontoTuristico;

import java.util.List;

public class PraiaCompletaResponse {

    private List<Praia> praia;                 // front espera lista
    private String fotos;                      // JSON string: {"results":[...],"location":{lat,lng}}
    private List<PontoTuristico> pontosTuristicos;

    public List<Praia> getPraia() { return praia; }
    public void setPraia(List<Praia> praia) { this.praia = praia; }

    public String getFotos() { return fotos; }
    public void setFotos(String fotos) { this.fotos = fotos; }

    public List<PontoTuristico> getPontosTuristicos() { return pontosTuristicos; }
    public void setPontosTuristicos(List<PontoTuristico> pontosTuristicos) { this.pontosTuristicos = pontosTuristicos; }
}