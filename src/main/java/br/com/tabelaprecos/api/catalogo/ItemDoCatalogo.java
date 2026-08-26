package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O que sai para o público.
 *
 * <p>Não tem custo, não tem markup e não tem a descrição crua — que termina
 * com o preço em dólar que o fornecedor cobrou. Esta é a fronteira: se um
 * campo desses aparecer aqui, vazou.
 */
public record ItemDoCatalogo(
        String sku,
        String nome,
        String marca,
        String tipo,
        String modelo,
        String armazenamento,
        String memoriaRam,
        String cor,
        String grade,
        String categoria,
        BigDecimal precoBrl,
        BigDecimal precoSemDescontoBrl,
        /** Nulo quando o produto é novo ou o preço não mudou. */
        Variacao variacao,
        LocalDate atualizadoEm) {
}
