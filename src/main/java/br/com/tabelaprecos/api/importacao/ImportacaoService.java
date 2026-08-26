package br.com.tabelaprecos.api.importacao;

import br.com.tabelaprecos.api.catalogo.PrecoDiario;
import br.com.tabelaprecos.api.catalogo.PrecoDiarioRepository;
import br.com.tabelaprecos.api.catalogo.Produto;
import br.com.tabelaprecos.api.catalogo.ProdutoRepository;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportacaoService {

    private final ImportacaoRepository importacoes;
    private final ProdutoRepository produtos;
    private final PrecoDiarioRepository precos;

    public ImportacaoService(
            ImportacaoRepository importacoes,
            ProdutoRepository produtos,
            PrecoDiarioRepository precos) {
        this.importacoes = importacoes;
        this.produtos = produtos;
        this.precos = precos;
    }

    /**
     * Grava a tabela do dia.
     *
     * <p>Reimportar a mesma data corrige o retrato em vez de criar um segundo:
     * a chave de {@code preco_diario} é produto mais data, e o serviço
     * atualiza a linha existente. Sem isso, subir o arquivo duas vezes por
     * engano estragaria o histórico em silêncio.
     */
    @Transactional
    public ResumoDaImportacao registrar(NovaImportacao nova) {
        Importacao importacao = importacoes.save(new Importacao(
                nova.origem(),
                nova.dataReferencia(),
                nova.cotacao(),
                nova.itens().size(),
                nova.linhasIgnoradas(),
                nova.linhasComErro()));

        int novos = 0;
        int atualizados = 0;

        for (NovaImportacao.ItemImportado item : nova.itens()) {
            Produto produto = produtos.findBySku(item.sku()).orElse(null);
            if (produto == null) {
                produto = produtos.save(new Produto(
                        item.sku(),
                        item.descricaoRaw(),
                        nomeDeExibicao(item),
                        item.marca(),
                        item.tipo(),
                        item.categoria()));
                novos++;
            }
            produto.atualizarDescricao(
                    item.descricaoRaw(),
                    nomeDeExibicao(item),
                    item.marca(),
                    item.tipo(),
                    item.modelo(),
                    item.armazenamento(),
                    item.memoriaRam(),
                    item.cor(),
                    item.grade(),
                    item.categoria());

            Produto gravado = produto;
            precos.findByProdutoIdAndData(gravado.getId(), nova.dataReferencia())
                    .ifPresentOrElse(
                            existente -> {
                                existente.corrigir(
                                        importacao.getId(),
                                        item.custoUsd(),
                                        nova.cotacao(),
                                        item.markup(),
                                        item.freteBrl(),
                                        item.precoBaseBrl());
                                precos.save(existente);
                            },
                            () -> precos.save(new PrecoDiario(
                                    gravado,
                                    nova.dataReferencia(),
                                    importacao.getId(),
                                    item.custoUsd(),
                                    nova.cotacao(),
                                    item.markup(),
                                    item.freteBrl(),
                                    item.precoBaseBrl())));
            atualizados++;
        }

        return new ResumoDaImportacao(
                importacao.getId(),
                nova.dataReferencia(),
                nova.itens().size(),
                novos,
                atualizados,
                nova.linhasIgnoradas(),
                nova.linhasComErro());
    }

    @Transactional(readOnly = true)
    public List<Importacao> historico() {
        return importacoes.findAllByOrderByDataReferenciaDescIdDesc();
    }

    /**
     * O nome que a vitrine mostra, montado dos campos já interpretados.
     *
     * <p>Nunca sai da descrição crua: ela termina com o custo em dólar.
     */
    private static String nomeDeExibicao(NovaImportacao.ItemImportado item) {
        String nome = Stream.of(
                        item.marca(),
                        item.modelo() != null ? item.modelo() : item.tipo(),
                        item.armazenamento(),
                        item.cor(),
                        item.grade())
                .filter(parte -> parte != null && !parte.isBlank())
                .map(String::trim)
                .reduce((a, b) -> a + " " + b)
                .orElse(item.sku())
                .toUpperCase(Locale.ROOT);

        return nome.length() > 180 ? nome.substring(0, 180) : nome;
    }
}
