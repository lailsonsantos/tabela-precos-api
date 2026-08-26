package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Um ponto da linha do tempo de um produto.
 *
 * <p>Vale o preço base, sem os ajustes comerciais: se o histórico respondesse
 * ao desconto de hoje, mudar o desconto reescreveria o passado no gráfico.
 */
public record PontoDoHistorico(LocalDate data, BigDecimal precoBaseBrl) {
}
