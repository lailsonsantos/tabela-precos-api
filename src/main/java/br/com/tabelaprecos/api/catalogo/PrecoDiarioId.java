package br.com.tabelaprecos.api.catalogo;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** Chave de {@link PrecoDiario}: um retrato por produto por dia. */
public class PrecoDiarioId implements Serializable {

    private Long produto;
    private LocalDate data;

    public PrecoDiarioId() {
    }

    public PrecoDiarioId(Long produto, LocalDate data) {
        this.produto = produto;
        this.data = data;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        return outro instanceof PrecoDiarioId id
                && Objects.equals(produto, id.produto)
                && Objects.equals(data, id.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(produto, data);
    }
}
