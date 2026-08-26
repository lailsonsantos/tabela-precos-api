package br.com.tabelaprecos.api.importacao;

import java.time.LocalDate;

/** O que a tela de admin mostra depois de confirmar. */
public record ResumoDaImportacao(
        Long id,
        LocalDate dataReferencia,
        int itens,
        int produtosNovos,
        int precosAtualizados,
        int linhasIgnoradas,
        int linhasComErro) {
}
