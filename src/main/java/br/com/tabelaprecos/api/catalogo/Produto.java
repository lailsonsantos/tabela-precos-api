package br.com.tabelaprecos.api.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * O que o fornecedor vende, sem preço.
 *
 * <p>Preço não mora aqui de propósito: um produto atravessa muitas tabelas, e
 * cada tabela vira uma linha em {@link PrecoDiario}.
 */
@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(name = "descricao_raw", nullable = false)
    private String descricaoRaw;

    /** O que a vitrine mostra. Nunca contém preço. */
    @Column(name = "nome_exibicao", nullable = false)
    private String nomeExibicao;

    @Column(nullable = false)
    private String marca;

    @Column(nullable = false)
    private String tipo;

    private String modelo;
    private String armazenamento;

    @Column(name = "memoria_ram")
    private String memoriaRam;

    private String cor;
    private String grade;

    @Column(nullable = false)
    private String categoria;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    protected Produto() {
    }

    public Produto(
            String sku, String descricaoRaw, String nomeExibicao, String marca, String tipo, String categoria) {
        this.sku = sku;
        this.descricaoRaw = descricaoRaw;
        this.nomeExibicao = nomeExibicao;
        this.marca = marca;
        this.tipo = tipo;
        this.categoria = categoria;
    }

    public void atualizarDescricao(
            String descricaoRaw,
            String nomeExibicao,
            String marca,
            String tipo,
            String modelo,
            String armazenamento,
            String memoriaRam,
            String cor,
            String grade,
            String categoria) {
        this.descricaoRaw = descricaoRaw;
        this.nomeExibicao = nomeExibicao;
        this.marca = marca;
        this.tipo = tipo;
        this.modelo = modelo;
        this.armazenamento = armazenamento;
        this.memoriaRam = memoriaRam;
        this.cor = cor;
        this.grade = grade;
        this.categoria = categoria;
        this.atualizadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getDescricaoRaw() {
        return descricaoRaw;
    }

    public String getNomeExibicao() {
        return nomeExibicao;
    }

    public String getMarca() {
        return marca;
    }

    public String getTipo() {
        return tipo;
    }

    public String getModelo() {
        return modelo;
    }

    public String getArmazenamento() {
        return armazenamento;
    }

    public String getMemoriaRam() {
        return memoriaRam;
    }

    public String getCor() {
        return cor;
    }

    public String getGrade() {
        return grade;
    }

    public String getCategoria() {
        return categoria;
    }
}
