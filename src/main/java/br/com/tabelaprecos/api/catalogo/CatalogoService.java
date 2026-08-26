package br.com.tabelaprecos.api.catalogo;

import br.com.tabelaprecos.api.parametro.Parametro;
import br.com.tabelaprecos.api.parametro.ParametroRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogoService {

    private final PrecoDiarioRepository precos;
    private final ParametroRepository parametros;
    private final CalculadoraDeVitrine calculadora;

    public CatalogoService(
            PrecoDiarioRepository precos,
            ParametroRepository parametros,
            CalculadoraDeVitrine calculadora) {
        this.precos = precos;
        this.parametros = parametros;
        this.calculadora = calculadora;
    }

    public Page<ItemDoCatalogo> vitrine(
            String busca, String categoria, String marca, Pageable pagina) {

        Optional<java.time.LocalDate> dia = precos.ultimaData();
        if (dia.isEmpty()) {
            return Page.empty(pagina);
        }

        // Os parâmetros vêm de uma vez: são poucos e evitam uma consulta por
        // item da página.
        Map<String, Parametro> porEscopo = parametros.findAll().stream()
                .collect(Collectors.toMap(Parametro::getEscopo, Function.identity()));
        Parametro global = porEscopo.getOrDefault(Parametro.GLOBAL, new Parametro(Parametro.GLOBAL));

        return precos.doDia(dia.get(), semFiltro(categoria), semFiltro(marca), semFiltro(busca), pagina)
                .map(preco -> montar(preco, porEscopo.getOrDefault(preco.getProduto().getCategoria(), global)));
    }

    public FiltrosDoCatalogo filtros() {
        return precos.ultimaData()
                .map(dia -> new FiltrosDoCatalogo(dia, precos.categoriasDe(dia), precos.marcasDe(dia)))
                .orElseGet(FiltrosDoCatalogo::vazio);
    }

    public List<PontoDoHistorico> historico(String sku) {
        return precos.historicoDoSku(sku).stream()
                .map(preco -> new PontoDoHistorico(preco.getData(), preco.getPrecoBaseBrl()))
                .toList();
    }

    private ItemDoCatalogo montar(PrecoDiario preco, Parametro ajuste) {
        Produto produto = preco.getProduto();
        PrecoDeVitrine vitrine = calculadora.aplicar(preco.getPrecoBaseBrl(), ajuste);

        return new ItemDoCatalogo(
                produto.getSku(),
                produto.getNomeExibicao(),
                produto.getMarca(),
                produto.getTipo(),
                produto.getModelo(),
                produto.getArmazenamento(),
                produto.getMemoriaRam(),
                produto.getCor(),
                produto.getGrade(),
                produto.getCategoria(),
                vitrine.precoFinalBrl(),
                vitrine.precoBaseBrl(),
                preco.getData());
    }

    /** Filtro não informado vira string vazia: nulo confunde o Postgres. */
    private static String semFiltro(String valor) {
        return valor == null || valor.isBlank() ? "" : valor.trim();
    }
}
