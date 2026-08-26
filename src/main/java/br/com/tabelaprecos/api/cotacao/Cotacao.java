package br.com.tabelaprecos.api.cotacao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Quanto vale um dólar hoje.
 *
 * <p>Na planilha do fornecedor isso era o número 5,23 repetido dentro de cada
 * fórmula. Aqui é um dado só, com data de atualização, que o importador
 * consulta antes de calcular a tabela do dia.
 */
@Entity
@Table(name = "cotacao")
public class Cotacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "valor_brl", nullable = false)
    private BigDecimal valorBrl;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    protected Cotacao() {
    }

    /**
     * Registra uma cotação nova e a hora em que ela passou a valer.
     *
     * <p>As tabelas já importadas não mudam: cada linha de {@code preco_diario}
     * guardou a cotação do dia em que foi calculada.
     *
     * @param valorBrl quantos reais vale um dólar
     */
    public void atualizar(BigDecimal valorBrl) {
        this.valorBrl = valorBrl;
        this.atualizadoEm = Instant.now();
    }

    /** @return quantos reais vale um dólar hoje. */
    public BigDecimal getValorBrl() {
        return valorBrl;
    }

    /** @return quando alguém mexeu nisto pela última vez. */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
