package br.com.tabelaprecos.api.importacao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportacaoRepository extends JpaRepository<Importacao, Long> {

    List<Importacao> findAllByOrderByDataReferenciaDescIdDesc();
}
