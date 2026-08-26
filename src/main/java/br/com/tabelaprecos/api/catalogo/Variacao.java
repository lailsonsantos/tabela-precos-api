package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Quanto um preço andou desde a tabela anterior. */
public record Variacao(BigDecimal anteriorBrl, BigDecimal diferencaBrl, BigDecimal percentual) {

    private static final int CASAS = 2;

    /** Devolve null quando não há tabela anterior: o produto é novo. */
    static Variacao entre(BigDecimal anterior, BigDecimal atual) {
        if (anterior == null || atual == null || anterior.signum() == 0) {
            return null;
        }
        BigDecimal diferenca = atual.subtract(anterior).setScale(CASAS, RoundingMode.HALF_UP);
        if (diferenca.signum() == 0) {
            return null;
        }
        BigDecimal percentual = diferenca
                .multiply(BigDecimal.valueOf(100))
                .divide(anterior, CASAS, RoundingMode.HALF_UP);

        return new Variacao(anterior, diferenca, percentual);
    }
}
