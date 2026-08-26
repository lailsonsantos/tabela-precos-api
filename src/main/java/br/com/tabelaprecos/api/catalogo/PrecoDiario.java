package br.com.tabelaprecos.api.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O retrato de um preço num dia. Imutável depois de gravado.
 *
 * <p>Guarda a conta aberta — custo, cotação, markup e frete — e não só o
 * resultado, porque daqui a seis meses a pergunta não vai ser "quanto custava"
 * e sim "por que custava isso".
 */
@Entity
@Table(name = "preco_diario")
@IdClass(PrecoDiarioId.class)
public class PrecoDiario {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    @Id
    @Column(nullable = false)
    private LocalDate data;

    @Column(name = "importacao_id", nullable = false)
    private Long importacaoId;

    @Column(name = "custo_usd", nullable = false)
    private BigDecimal custoUsd;

    @Column(nullable = false)
    private BigDecimal cotacao;

    private BigDecimal markup;

    @Column(name = "frete_brl", nullable = false)
    private BigDecimal freteBrl;

    @Column(name = "preco_base_brl", nullable = false)
    private BigDecimal precoBaseBrl;

    protected PrecoDiario() {
    }

    public PrecoDiario(
            Produto produto,
            LocalDate data,
            Long importacaoId,
            BigDecimal custoUsd,
            BigDecimal cotacao,
            BigDecimal markup,
            BigDecimal freteBrl,
            BigDecimal precoBaseBrl) {
        this.produto = produto;
        this.data = data;
        this.importacaoId = importacaoId;
        this.custoUsd = custoUsd;
        this.cotacao = cotacao;
        this.markup = markup;
        this.freteBrl = freteBrl;
        this.precoBaseBrl = precoBaseBrl;
    }

    /** Reimportar o mesmo dia corrige o retrato em vez de criar um segundo. */
    public void corrigir(
            Long importacaoId,
            BigDecimal custoUsd,
            BigDecimal cotacao,
            BigDecimal markup,
            BigDecimal freteBrl,
            BigDecimal precoBaseBrl) {
        this.importacaoId = importacaoId;
        this.custoUsd = custoUsd;
        this.cotacao = cotacao;
        this.markup = markup;
        this.freteBrl = freteBrl;
        this.precoBaseBrl = precoBaseBrl;
    }

    public Produto getProduto() {
        return produto;
    }

    public LocalDate getData() {
        return data;
    }

    public BigDecimal getCustoUsd() {
        return custoUsd;
    }

    public BigDecimal getCotacao() {
        return cotacao;
    }

    public BigDecimal getMarkup() {
        return markup;
    }

    public BigDecimal getFreteBrl() {
        return freteBrl;
    }

    public BigDecimal getPrecoBaseBrl() {
        return precoBaseBrl;
    }
}
