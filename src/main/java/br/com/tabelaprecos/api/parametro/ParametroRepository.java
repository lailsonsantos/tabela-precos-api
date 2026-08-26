package br.com.tabelaprecos.api.parametro;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroRepository extends JpaRepository<Parametro, Long> {

    Optional<Parametro> findByEscopo(String escopo);
}
