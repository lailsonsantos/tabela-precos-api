package br.com.tabelaprecos.api.catalogo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PrecoDiarioRepository extends JpaRepository<PrecoDiario, PrecoDiarioId> {

    @Query("SELECT MAX(p.data) FROM PrecoDiario p")
    Optional<LocalDate> ultimaData();

    Optional<PrecoDiario> findByProdutoIdAndData(Long produtoId, LocalDate data);

    /**
     * O catálogo é sempre a tabela mais recente. Produto que sumiu da última
     * planilha some do catálogo, e é isso que se espera: ele saiu de linha.
     *
     * <p>Filtro ausente chega como string vazia, não como nulo. Com nulo o
     * Postgres não consegue inferir o tipo do parâmetro e falha com
     * {@code function lower(bytea) does not exist}, que manda procurar o
     * problema no lugar errado.
     */
    @Query(
            countQuery = """
            SELECT COUNT(p) FROM PrecoDiario p
            JOIN p.produto produto
            WHERE p.data = :data
              AND (:categoria = '' OR produto.categoria = :categoria)
              AND (:marca = '' OR produto.marca = :marca)
              AND (:busca = '' OR LOWER(produto.nomeExibicao) LIKE LOWER(CONCAT('%', :busca, '%')))
              AND (:semSelecao = TRUE OR produto.sku IN :skus)
            """,
            value = """
            SELECT p FROM PrecoDiario p
            JOIN FETCH p.produto produto
            WHERE p.data = :data
              AND (:categoria = '' OR produto.categoria = :categoria)
              AND (:marca = '' OR produto.marca = :marca)
              AND (:busca = '' OR LOWER(produto.nomeExibicao) LIKE LOWER(CONCAT('%', :busca, '%')))
              AND (:semSelecao = TRUE OR produto.sku IN :skus)
            """)
    Page<PrecoDiario> doDia(
            @Param("data") LocalDate data,
            @Param("categoria") String categoria,
            @Param("marca") String marca,
            @Param("busca") String busca,
            @Param("semSelecao") boolean semSelecao,
            @Param("skus") Collection<String> skus,
            Pageable pagina);

    @Query("""
            SELECT p FROM PrecoDiario p
            WHERE p.produto.sku = :sku
            ORDER BY p.data ASC
            """)
    List<PrecoDiario> historicoDoSku(@Param("sku") String sku);

    /**
     * As opções que a tela oferece nos filtros.
     *
     * <p>Sai da tabela do dia, e não de uma lista fixa no código: categoria
     * que o fornecedor parou de mandar some do filtro sozinha, em vez de
     * virar uma opção que não devolve nada.
     */
    /** As datas que existem, da mais nova para a mais velha. */
    @Query("SELECT DISTINCT p.data FROM PrecoDiario p ORDER BY 1 DESC")
    List<LocalDate> datasDisponiveis();

    /** Os preços de um dia inteiro, para comparar com outro. */
    @Query("SELECT p FROM PrecoDiario p JOIN FETCH p.produto WHERE p.data = :data")
    List<PrecoDiario> doDiaInteiro(@Param("data") LocalDate data);

    /**
     * O preço anterior dos produtos que estão na página, numa consulta só.
     * Buscar um a um seria uma ida ao banco por cartão da vitrine.
     */
    @Query("""
            SELECT p FROM PrecoDiario p
            WHERE p.data = :data AND p.produto.sku IN :skus
            """)
    List<PrecoDiario> doDiaParaOsSkus(
            @Param("data") LocalDate data, @Param("skus") Collection<String> skus);

    @Query("SELECT DISTINCT p.produto.categoria FROM PrecoDiario p WHERE p.data = :data ORDER BY 1")
    List<String> categoriasDe(@Param("data") LocalDate data);

    @Query("SELECT DISTINCT p.produto.marca FROM PrecoDiario p WHERE p.data = :data ORDER BY 1")
    List<String> marcasDe(@Param("data") LocalDate data);
}
