package br.com.tabelaprecos.api;

import br.com.tabelaprecos.api.catalogo.PrecoDiarioRepository;
import br.com.tabelaprecos.api.catalogo.ProdutoRepository;
import br.com.tabelaprecos.api.importacao.ImportacaoRepository;
import br.com.tabelaprecos.api.cotacao.CotacaoRepository;
import br.com.tabelaprecos.api.importacao.NovaImportacao;
import br.com.tabelaprecos.api.parametro.Parametro;
import br.com.tabelaprecos.api.parametro.ParametroRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base dos testes de integração: Postgres de verdade, descartável, subido pelo
 * Testcontainers.
 *
 * <p>H2 seria mais rápido e mentiria em coisas que importam aqui — tipo
 * NUMERIC, chave primária composta e as restrições CHECK da migration. O que
 * não é exercitado contra Postgres não está testado.
 */
@SpringBootTest(properties = {
    "app.jwt.segredo=segredo-de-teste-com-mais-de-32-caracteres",
    "app.admin.email=admin@teste.local",
    "app.admin.senha=senha-de-teste"
})
@AutoConfigureMockMvc
public abstract class SuporteDeIntegracao {

    /**
     * Um container para a suíte inteira, e não um por classe.
     *
     * <p>Com {@code @Container} o JUnit derruba e sobe o Postgres a cada
     * classe, enquanto o Spring reaproveita o contexto em cache — e o pool de
     * conexões continua apontando para a porta do container que já morreu. O
     * sintoma é "connection refused" na segunda classe de teste. Subir na mão
     * uma vez só resolve; o Ryuk do Testcontainers derruba no fim da JVM.
     */
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    protected static final String EMAIL_ADMIN = "admin@teste.local";
    protected static final String SENHA_ADMIN = "senha-de-teste";
    protected static final LocalDate DIA = LocalDate.of(2026, 8, 25);
    protected static final BigDecimal COTACAO = new BigDecimal("5.23");

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected ProdutoRepository produtos;
    @Autowired protected PrecoDiarioRepository precos;
    @Autowired protected ImportacaoRepository importacoes;
    @Autowired protected ParametroRepository parametros;
    @Autowired protected CotacaoRepository cotacoes;

    @BeforeEach
    void limparOBanco() {
        precos.deleteAllInBatch();
        produtos.deleteAllInBatch();
        importacoes.deleteAllInBatch();

        // Parâmetro e cotação são estado compartilhado e sobrevivem à troca de
        // classe de teste. Um teste que ajusta o desconto para 20% deixaria o
        // próximo vendo preço com desconto sem nada no código dele explicando
        // por quê — e o culpado seria outro arquivo.
        parametros.deleteAll();
        parametros.save(new Parametro(Parametro.GLOBAL));

        cotacoes.findAll().forEach(cotacao -> {
            cotacao.atualizar(COTACAO);
            cotacoes.save(cotacao);
        });
    }

    protected static NovaImportacao.ItemImportado item(
            String sku, String modelo, String cor, String categoria, String precoBase) {
        return new NovaImportacao.ItemImportado(
                sku,
                sku + " CEL APPLE " + modelo + " " + cor + " /UNI 121.00 |",
                "APPLE",
                "CELULAR",
                modelo,
                "128GB",
                "8GB",
                cor,
                null,
                categoria,
                new BigDecimal("121.00"),
                new BigDecimal("0.0700"),
                new BigDecimal("60.00"),
                new BigDecimal(precoBase));
    }

    protected static NovaImportacao importacaoCom(LocalDate dia, NovaImportacao.ItemImportado... itens) {
        return new NovaImportacao(
                "TABELA GERAL 25-08.xlsx", dia, COTACAO, 2, 0, List.of(itens));
    }
}
