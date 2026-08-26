package br.com.tabelaprecos.api.importacao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Registro de que uma tabela do fornecedor entrou, e de como ela entrou. */
@Entity
@Table(name = "importacao")
public class Importacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String origem;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "cotacao_usd", nullable = false)
    private BigDecimal cotacaoUsd;

    @Column(nullable = false)
    private int itens;

    @Column(name = "linhas_ignoradas", nullable = false)
    private int linhasIgnoradas;

    @Column(name = "linhas_com_erro", nullable = false)
    private int linhasComErro;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    protected Importacao() {
    }

    public Importacao(
            String origem,
            LocalDate dataReferencia,
            BigDecimal cotacaoUsd,
            int itens,
            int linhasIgnoradas,
            int linhasComErro) {
        this.origem = origem;
        this.dataReferencia = dataReferencia;
        this.cotacaoUsd = cotacaoUsd;
        this.itens = itens;
        this.linhasIgnoradas = linhasIgnoradas;
        this.linhasComErro = linhasComErro;
    }

    public Long getId() {
        return id;
    }

    public String getOrigem() {
        return origem;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public BigDecimal getCotacaoUsd() {
        return cotacaoUsd;
    }

    public int getItens() {
        return itens;
    }

    public int getLinhasIgnoradas() {
        return linhasIgnoradas;
    }

    public int getLinhasComErro() {
        return linhasComErro;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
