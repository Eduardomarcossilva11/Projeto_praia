package Br.com.ProjetoEduardo.Praia.ProjetoPraia.PontoTuristico;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia.Praia;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "ponto_turistico")
public class PontoTuristico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String nome;

    @Column(length =  1000)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Praia_id")
    @JsonBackReference
    private Praia praia;
}
