package br.com.tabelaprecos.api.cotacao;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela de uma linha só.
 *
 * <p>Não tem consulta própria de propósito: a unicidade é garantida no banco,
 * por um UNIQUE sobre uma coluna que o CHECK obriga a ser verdadeira, e não
 * por convenção no código.
 */
public interface CotacaoRepository extends JpaRepository<Cotacao, Long> {
}
