package br.com.tabelaprecos.api.catalogo;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

    private final CatalogoService catalogo;

    public CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public Page<ItemDoCatalogo> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "24") int tamanho,
            @RequestParam(defaultValue = "preco_asc") String ordem) {

        if (pagina < 0 || tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "página precisa ser zero ou mais e tamanho entre 1 e " + TAMANHO_MAXIMO);
        }

        return catalogo.vitrine(busca, categoria, marca, PageRequest.of(pagina, tamanho, ordenacao(ordem)));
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
