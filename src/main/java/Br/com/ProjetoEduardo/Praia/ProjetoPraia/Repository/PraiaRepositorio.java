package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Repository;


import Br.com.ProjetoEduardo.Praia.ProjetoPraia.Praia.Praia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PraiaRepositorio extends JpaRepository<Praia, Long> {
    List<Praia> findByNomeContainingIgnoreCase(String nome);
    List<Praia> findByCidadeContainingIgnoreCase(String cidade);
}