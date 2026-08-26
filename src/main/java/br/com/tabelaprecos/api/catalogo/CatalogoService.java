package br.com.tabelaprecos.api.catalogo;

import br.com.tabelaprecos.api.parametro.Parametro;
import br.com.tabelaprecos.api.parametro.ParametroRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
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

    /**
     * @param precos de onde saem os retratos diários
     * @param parametros os ajustes comerciais, carregados de uma vez por página
     * @param calculadora aplica os ajustes na leitura
     */
    public CatalogoService(
            PrecoDiarioRepository precos,
            ParametroRepository parametros,
            CalculadoraDeVitrine calculadora) {
        this.precos = precos;
        this.parametros = parametros;
        this.calculadora = calculadora;
    }

    /**
     * A página do catálogo, sempre sobre a tabela mais recente.
     *
     * @param busca trecho do nome; vazio ou nulo não filtra
     * @param categoria nome exato da aba de origem; vazio ou nulo não filtra
     * @param marca nome exato da marca; vazio ou nulo não filtra
     * @param skus seleção vinda de um link compartilhado; vazia significa tudo
     * @param pagina página e ordenação, já validadas pelo controlador
     * @return itens sem custo e sem markup, cada um com a variação desde a
     *     tabela anterior quando ela existe
     */
    public Page<ItemDoCatalogo> vitrine(
            String busca, String categoria, String marca, List<String> skus, Pageable pagina) {

        List<LocalDate> datas = precos.datasDisponiveis();
        if (datas.isEmpty()) {
            return Page.empty(pagina);
        }
        LocalDate hoje = datas.get(0);
        LocalDate anterior = datas.size() > 1 ? datas.get(1) : null;

        Map<String, Parametro> porEscopo = parametros.findAll().stream()
                .collect(Collectors.toMap(Parametro::getEscopo, Function.identity()));
        Parametro global = porEscopo.getOrDefault(Parametro.GLOBAL, new Parametro(Parametro.GLOBAL));

        Page<PrecoDiario> doDia = precos.doDia(
                hoje,
                semFiltro(categoria),
                semFiltro(marca),
                semFiltro(busca),
                skus.isEmpty(),
                // O IN precisa de algo dentro mesmo quando não há seleção, e o
                // sinalizador acima é quem decide se ele conta.
                skus.isEmpty() ? List.of("") : skus,
                pagina);

        Map<String, BigDecimal> precoAnterior = precosAnteriores(anterior, doDia);

        return doDia.map(preco -> montar(
                preco,
                porEscopo.getOrDefault(preco.getProduto().getCategoria(), global),
                precoAnterior.get(preco.getProduto().getSku())));
    }

    /** Uma consulta só para toda a página, em vez de uma por cartão. */
    private Map<String, BigDecimal> precosAnteriores(LocalDate anterior, Page<PrecoDiario> pagina) {
        if (anterior == null || pagina.isEmpty()) {
            return Map.of();
        }
        List<String> skus = pagina.getContent().stream()
                .map(preco -> preco.getProduto().getSku())
                .toList();

        return precos.doDiaParaOsSkus(anterior, skus).stream()
                .collect(Collectors.toMap(
                        preco -> preco.getProduto().getSku(), PrecoDiario::getPrecoBaseBrl));
    }

    /**
     * @return as datas com tabela carregada, da mais nova para a mais velha
     */
    public List<LocalDate> datas() {
        return precos.datasDisponiveis();
    }

    /**
     * @return as categorias e marcas que existem na tabela do dia, para a tela
     *     não oferecer filtro que não devolve nada
     */
    public FiltrosDoCatalogo filtros() {
        return precos.ultimaData()
                .map(dia -> new FiltrosDoCatalogo(dia, precos.categoriasDe(dia), precos.marcasDe(dia)))
                .orElseGet(FiltrosDoCatalogo::vazio);
    }

    /**
     * A linha do tempo de um produto, em preço de tabela.
     *
     * @param sku código do produto
     * @return um ponto por tabela carregada, da mais velha para a mais nova;
     *     vazio se o SKU nunca apareceu
     */
    public List<PontoDoHistorico> historico(String sku) {
        return precos.historicoDoSku(sku).stream()
                .map(preco -> new PontoDoHistorico(preco.getData(), preco.getPrecoBaseBrl()))
                .toList();
    }

    /**
     * O que entrou, saiu e mudou de preço entre duas tabelas.
     *
     * <p>As duas datas vêm inteiras para a memória. São novecentas linhas por
     * data — comparar no banco renderia uma consulta difícil de ler para
     * economizar alguns milissegundos numa tela que ninguém abre o dia todo.
     *
     * @param de data da tabela mais antiga
     * @param para data da tabela mais recente
     * @return as três listas, com as mudanças ordenadas pelo maior movimento
     */
    public Comparacao comparar(LocalDate de, LocalDate para) {
        Map<String, PrecoDiario> antes = porSku(precos.doDiaInteiro(de));
        Map<String, PrecoDiario> depois = porSku(precos.doDiaInteiro(para));

        List<ItemComparado> entraram = depois.values().stream()
                .filter(preco -> !antes.containsKey(preco.getProduto().getSku()))
                .map(preco -> comparado(preco, null, preco.getPrecoBaseBrl()))
                .sorted(Comparator.comparing(ItemComparado::nome))
                .toList();

        List<ItemComparado> sairam = antes.values().stream()
                .filter(preco -> !depois.containsKey(preco.getProduto().getSku()))
                .map(preco -> comparado(preco, preco.getPrecoBaseBrl(), null))
                .sorted(Comparator.comparing(ItemComparado::nome))
                .toList();

        List<ItemComparado> mudaram = depois.values().stream()
                .filter(preco -> antes.containsKey(preco.getProduto().getSku()))
                .map(preco -> {
                    BigDecimal antigo = antes.get(preco.getProduto().getSku()).getPrecoBaseBrl();
                    return comparado(preco, antigo, preco.getPrecoBaseBrl());
                })
                .filter(item -> item.variacaoBrl().signum() != 0)
                // Quem abre esta tela quer ver primeiro o que mais andou.
                .sorted(Comparator.comparing(
                        (ItemComparado item) -> item.variacaoBrl().abs()).reversed())
                .toList();

        return new Comparacao(de, para, entraram, sairam, mudaram);
    }

    private static Map<String, PrecoDiario> porSku(List<PrecoDiario> precos) {
        return precos.stream()
                .collect(Collectors.toMap(preco -> preco.getProduto().getSku(), Function.identity()));
    }

    private static ItemComparado comparado(
            PrecoDiario preco, BigDecimal antes, BigDecimal depois) {

        Variacao variacao = Variacao.entre(antes, depois);
        return new ItemComparado(
                preco.getProduto().getSku(),
                preco.getProduto().getNomeExibicao(),
                preco.getProduto().getCategoria(),
                antes,
                depois,
                variacao == null ? BigDecimal.ZERO : variacao.diferencaBrl(),
                variacao == null ? BigDecimal.ZERO : variacao.percentual());
    }

    private ItemDoCatalogo montar(PrecoDiario preco, Parametro ajuste, BigDecimal anterior) {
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
                // A variação é sobre o preço base, e não sobre o da vitrine:
                // se respondesse ao desconto de hoje, mudar o desconto faria o
                // catálogo inteiro parecer que subiu de preço.
                Variacao.entre(anterior, preco.getPrecoBaseBrl()),
                preco.getData());
    }

    private static String semFiltro(String valor) {
        return valor == null || valor.isBlank() ? "" : valor.trim();
    }
}
