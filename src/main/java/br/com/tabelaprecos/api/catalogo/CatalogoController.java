package br.com.tabelaprecos.api.catalogo;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** A parte pública. Nada aqui exige autenticação e nada aqui expõe custo. */
@RestController
@RequestMapping("/catalogo")
public class CatalogoController {

    private static final int TAMANHO_MAXIMO = 100;

    /** Um link com mil SKUs não é uma seleção: é a tabela inteira disfarçada. */
    private static final int SELECAO_MAXIMA = 60;

    private final CatalogoService catalogo;

    public CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public Page<ItemDoCatalogo> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) List<String> skus,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "24") int tamanho,
            @RequestParam(defaultValue = "preco_asc") String ordem) {

        if (pagina < 0 || tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "página precisa ser zero ou mais e tamanho entre 1 e " + TAMANHO_MAXIMO);
        }

        List<String> selecionados = skus == null ? List.of() : skus;
        if (selecionados.size() > SELECAO_MAXIMA) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "seleção de no máximo " + SELECAO_MAXIMA + " produtos por link");
        }

        return catalogo.vitrine(
                busca, categoria, marca, selecionados, PageRequest.of(pagina, tamanho, ordenacao(ordem)));
    }

    /** As datas com tabela carregada, da mais nova para a mais velha. */
    @GetMapping("/datas")
    public List<LocalDate> datas() {
        return catalogo.datas();
    }

    /**
     * O que mudou entre duas tabelas.
     *
     * <p>É público como o resto do catálogo: só compara preço de venda, e o
     * cliente que recebeu duas tabelas por WhatsApp já podia fazer essa conta.
     */
    @GetMapping("/comparacao")
    public Comparacao comparar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate para) {

        if (de.isAfter(para)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "a data inicial precisa vir antes da final");
        }
        if (de.equals(para)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "escolha duas datas diferentes");
        }
        return catalogo.comparar(de, para);
    }

    /**
     * Ordem vem de uma lista fechada. Repassar o parâmetro direto para o
     * {@code Sort} deixaria o cliente ordenar por qualquer coluna da entidade,
     * inclusive as que não podem aparecer para o público.
     */
    private static Sort ordenacao(String ordem) {
        return switch (ordem) {
            case "preco_asc" -> Sort.by(Sort.Direction.ASC, "precoBaseBrl");
            case "preco_desc" -> Sort.by(Sort.Direction.DESC, "precoBaseBrl");
            case "nome" -> Sort.by(Sort.Direction.ASC, "produto.nomeExibicao");
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "ordem desconhecida: " + ordem);
        };
    }

    @GetMapping("/filtros")
    public FiltrosDoCatalogo filtros() {
        return catalogo.filtros();
    }

    @GetMapping("/{sku}/historico")
    public List<PontoDoHistorico> historico(@PathVariable String sku) {
        List<PontoDoHistorico> pontos = catalogo.historico(sku);
        if (pontos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "produto sem histórico: " + sku);
        }
        return pontos;
    }
}
