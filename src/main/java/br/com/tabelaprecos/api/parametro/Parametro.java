package br.com.tabelaprecos.api.parametro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Os ajustes comerciais que a planilha do fornecedor não tem.
 *
 * <p>Ficam fora de {@code preco_diario} de propósito: são aplicados na leitura,
 * então mudar o desconto de hoje não reescreve o histórico de ontem.
 *
 * <p>O escopo {@code GLOBAL} vale para tudo. Qualquer outro valor casa com a
 * categoria do produto e ganha do global.
 */
@Entity
@Table(name = "parametro")
public class Parametro {

    public static final String GLOBAL = "GLOBAL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String escopo;

    @Column(name = "taxa_cartao_pct", nullable = false)
    private BigDecimal taxaCartaoPct = BigDecimal.ZERO;

    @Column(name = "juros_pct", nullable = false)
    private BigDecimal jurosPct = BigDecimal.ZERO;

    @Column(name = "desconto_pct", nullable = false)
    private BigDecimal descontoPct = BigDecimal.ZERO;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    protected Parametro() {
    }

    public Parametro(String escopo) {
        this.escopo = escopo;
    }

    public void ajustar(BigDecimal taxaCartaoPct, BigDecimal jurosPct, BigDecimal descontoPct) {
        this.taxaCartaoPct = taxaCartaoPct;
        this.jurosPct = jurosPct;
        this.descontoPct = descontoPct;
        this.atualizadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEscopo() {
        return escopo;
    }

    public BigDecimal getTaxaCartaoPct() {
        return taxaCartaoPct;
    }

    public BigDecimal getJurosPct() {
        return jurosPct;
    }

    public BigDecimal getDescontoPct() {
        return descontoPct;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
