package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Model.Foto;
import Br.com.ProjetoEduardo.Praia.ProjetoPraia.PontoTuristico.PontoTuristico;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Praia {


    private String nome;
    @Column
    private String cidade;
    private String estado;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(length = 1000)
    private String descricao;
    private String custoFaixa;
    private Integer custoMin;
    private Integer custoMax;

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCustoFaixa() {
        return custoFaixa;
    }

    public void setCustoFaixa(String custoFaixa) {
        this.custoFaixa = custoFaixa;
    }

    public Integer getCustoMin() {
        return custoMin;
    }

    public void setCustoMin(Integer custoMin) {
        this.custoMin = custoMin;
    }

    public Integer getCustoMax() {
        return custoMax;
    }

    public void setCustoMax(Integer custoMax) {
        this.custoMax = custoMax;
    }

    public Praia(String descricao, long id, String estado, String cidade, String nome) {
        this.descricao = descricao;
        this.id = id;
        this.estado = estado;
        this.cidade = cidade;
        this.nome = nome;
        this.custoFaixa = getCustoFaixa();
        this.custoMax = getCustoMax();
        this.custoMin = getCustoMin();

    }

        @OneToMany(mappedBy = "praia", cascade = CascadeType.ALL,orphanRemoval = true)
        @JsonIgnoreProperties({"Praia"})
        private List<PontoTuristico> pontosTuristicos;

    @OneToMany(mappedBy = "praia", cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<Foto> fotos;

    }
