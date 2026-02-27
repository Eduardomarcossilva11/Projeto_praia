package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Model;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia.Praia;
import jakarta.persistence.*;

@Entity
public class Foto {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name="praia_id")
    private Praia praia;

    @Lob
    private byte[] imagem;

    private String contentType;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public byte[] getImagem() {
        return imagem;
    }

    public void setImagem(byte[] imagem) {
        this.imagem = imagem;
    }

    public Praia getPraia() {
        return praia;
    }

    public void setPraia(Praia praia) {
        this.praia = praia;
    }
}
