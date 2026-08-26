package br.com.tabelaprecos.api.importacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * O que o importador manda depois de ler a planilha.
 *
 * <p>Quem lê Excel é o importador, não esta API. Aqui chega o resultado da
 * leitura, já interpretado e já com o preço base calculado — inclusive as
 * contagens de linha ignorada e de erro, que a tela de admin mostra antes de o
 * usuário confirmar.
 */
public record NovaImportacao(
        @NotBlank String origem,
        @NotNull LocalDate dataReferencia,
        @NotNull @Positive BigDecimal cotacao,
        @PositiveOrZero int linhasIgnoradas,
        @PositiveOrZero int linhasComErro,
        @NotEmpty @Valid List<ItemImportado> itens) {

    public record ItemImportado(
            @NotBlank String sku,
            @NotBlank String descricaoRaw,
            @NotBlank String marca,
            @NotBlank String tipo,
            String modelo,
            String armazenamento,
            String memoriaRam,
            String cor,
            String grade,
            @NotBlank String categoria,
            @NotNull @PositiveOrZero BigDecimal custoUsd,
            @PositiveOrZero BigDecimal markup,
            @NotNull @PositiveOrZero BigDecimal freteBrl,
            @NotNull @PositiveOrZero BigDecimal precoBaseBrl) {
    }
}
