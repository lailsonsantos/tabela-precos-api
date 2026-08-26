package br.com.tabelaprecos.api.catalogo;

import java.time.LocalDate;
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
            """,
            value = """
            SELECT p FROM PrecoDiario p
            JOIN FETCH p.produto produto
            WHERE p.data = :data
              AND (:categoria = '' OR produto.categoria = :categoria)
              AND (:marca = '' OR produto.marca = :marca)
              AND (:busca = '' OR LOWER(produto.nomeExibicao) LIKE LOWER(CONCAT('%', :busca, '%')))
            """)
    Page<PrecoDiario> doDia(
            @Param("data") LocalDate data,
            @Param("categoria") String categoria,
            @Param("marca") String marca,
            @Param("busca") String busca,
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
    @Query("SELECT DISTINCT p.produto.categoria FROM PrecoDiario p WHERE p.data = :data ORDER BY 1")
    List<String> categoriasDe(@Param("data") LocalDate data);

    @Query("SELECT DISTINCT p.produto.marca FROM PrecoDiario p WHERE p.data = :data ORDER BY 1")
    List<String> marcasDe(@Param("data") LocalDate data);
}
