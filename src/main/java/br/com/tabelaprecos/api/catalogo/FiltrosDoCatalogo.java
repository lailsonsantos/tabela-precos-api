package br.com.tabelaprecos.api.catalogo;

import java.time.LocalDate;
import java.util.List;

/** O que a tela precisa saber para montar os filtros. */
public record FiltrosDoCatalogo(
        LocalDate dataReferencia, List<String> categorias, List<String> marcas) {

    static FiltrosDoCatalogo vazio() {
        return new FiltrosDoCatalogo(null, List.of(), List.of());
    }
}
