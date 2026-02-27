package Br.com.ProjetoEduardo.Praia.ProjetoPraia.Repository;

import Br.com.ProjetoEduardo.Praia.ProjetoPraia.PontoTuristico.PontoTuristico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PontoTuristicoRepository extends JpaRepository<PontoTuristico, Long> {
    List<PontoTuristico> findByPraiaId(Long praiaId);
}
