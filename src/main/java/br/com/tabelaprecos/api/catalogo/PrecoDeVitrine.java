package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;

/** O preço como o cliente vê: base, o que saiu e o que entrou. */
public record PrecoDeVitrine(
        BigDecimal precoBaseBrl,
        BigDecimal descontoBrl,
        BigDecimal acrescimosBrl,
        BigDecimal precoFinalBrl) {
}
