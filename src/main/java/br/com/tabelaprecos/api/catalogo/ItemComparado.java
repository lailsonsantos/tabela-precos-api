package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;

/**
 * Um produto nas duas pontas da comparação.
 *
 * <p>{@code precoDe} é nulo quando o produto entrou, e {@code precoPara} é
 * nulo quando saiu de linha. Preço base dos dois lados: comparar valores já
 * com desconto faria o histórico responder ao ajuste de hoje.
 */
public record ItemComparado(
        String sku,
        String nome,
        String categoria,
        BigDecimal precoDeBrl,
        BigDecimal precoParaBrl,
        BigDecimal variacaoBrl,
        BigDecimal variacaoPct) {
}
