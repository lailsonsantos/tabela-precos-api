package br.com.tabelaprecos.api.catalogo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import br.com.tabelaprecos.api.importacao.NovaImportacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

/**
 * Duas tabelas com uma semana de diferença: um produto subiu, um desceu, um
 * saiu de linha e um entrou.
 */
class HistoricoTest extends SuporteDeIntegracao {

    private static final java.time.LocalDate SEMANA_PASSADA = DIA.minusDays(7);

    @BeforeEach
    void carregarDuasTabelas() throws Exception {
        enviar(importacaoCom(
                SEMANA_PASSADA,
                item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "700.00"),
                item("126343-5", "IPHONE 16 PRO", "BRANCO", "APPLE LACRADO", "1200.00"),
                item("999999-9", "IPHONE 14", "AZUL", "APPLE LACRADO", "500.00")));

        enviar(importacaoCom(
                DIA,
                item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "757.75"),
                item("126343-5", "IPHONE 16 PRO", "BRANCO", "APPLE LACRADO", "1142.68"),
                item("132550-8", "IPHONE 17", "AZUL", "APPLE LACRADO", "900.00")));
    }

    @Test
    void lista_as_datas_da_mais_nova_para_a_mais_velha() throws Exception {
        mockMvc.perform(get("/catalogo/datas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value(DIA.toString()))
                .andExpect(jsonPath("$[1]").value(SEMANA_PASSADA.toString()));
    }

    @Test
    @DisplayName("a vitrine mostra quanto o preço andou desde a tabela anterior")
    void a_variacao_vem_junto_com_o_item() throws Exception {
        mockMvc.perform(get("/catalogo").param("busca", "IPHONE 16 128GB PRETO"))
                .andExpect(jsonPath("$.content[0].variacao.anteriorBrl").value(700.00))
                .andExpect(jsonPath("$.content[0].variacao.diferencaBrl").value(57.75))
                .andExpect(jsonPath("$.content[0].variacao.percentual").value(8.25));
    }

    @Test
    void produto_que_baixou_tem_variacao_negativa() throws Exception {
        mockMvc.perform(get("/catalogo").param("busca", "IPHONE 16 PRO"))
                .andExpect(jsonPath("$.content[0].variacao.diferencaBrl").value(-57.32));
    }

    @Test
    @DisplayName("produto novo não tem de onde variar")
    void produto_que_entrou_vem_sem_variacao() throws Exception {
        mockMvc.perform(get("/catalogo").param("busca", "IPHONE 17"))
                .andExpect(jsonPath("$.content[0].variacao").doesNotExist());
    }

    @Test
    @DisplayName("mudar o desconto não pode fazer o catálogo inteiro parecer que subiu")
    void a_variacao_ignora_os_ajustes_comerciais() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/admin/parametros/GLOBAL")
                        .with(SecurityMockMvcRequestPostProcessors.jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taxaCartaoPct\":0,\"jurosPct\":0,\"descontoPct\":0.20}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/catalogo").param("busca", "IPHONE 16 128GB PRETO"))
                .andExpect(jsonPath("$.content[0].precoBrl").value(606.20))
                .andExpect(jsonPath("$.content[0].variacao.diferencaBrl").value(57.75));
    }

    @Test
    void compara_o_que_entrou_saiu_e_mudou() throws Exception {
        mockMvc.perform(get("/catalogo/comparacao")
                        .param("de", SEMANA_PASSADA.toString())
                        .param("para", DIA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entraram.length()").value(1))
                .andExpect(jsonPath("$.entraram[0].sku").value("132550-8"))
                .andExpect(jsonPath("$.entraram[0].precoDeBrl").doesNotExist())
                .andExpect(jsonPath("$.sairam.length()").value(1))
                .andExpect(jsonPath("$.sairam[0].sku").value("999999-9"))
                .andExpect(jsonPath("$.mudaram.length()").value(2));
    }

    @Test
    @DisplayName("o que mais andou aparece primeiro")
    void mudancas_vem_ordenadas_pela_maior_diferenca() throws Exception {
        mockMvc.perform(get("/catalogo/comparacao")
                        .param("de", SEMANA_PASSADA.toString())
                        .param("para", DIA.toString()))
                // 57,75 para cima anda mais que 57,32 para baixo: a ordem é
                // pelo tamanho do movimento, não pelo sinal.
                .andExpect(jsonPath("$.mudaram[0].sku").value("112818-5"))
                .andExpect(jsonPath("$.mudaram[0].variacaoBrl").value(57.75))
                .andExpect(jsonPath("$.mudaram[1].variacaoBrl").value(-57.32));
    }

    @Test
    void datas_invertidas_ou_iguais_sao_recusadas() throws Exception {
        mockMvc.perform(get("/catalogo/comparacao")
                        .param("de", DIA.toString())
                        .param("para", SEMANA_PASSADA.toString()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/catalogo/comparacao")
                        .param("de", DIA.toString())
                        .param("para", DIA.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("o link com seleção mostra só os produtos escolhidos")
    void filtra_por_lista_de_skus() throws Exception {
        mockMvc.perform(get("/catalogo").param("skus", "112818-5,132550-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/catalogo"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void selecao_gigante_e_recusada() throws Exception {
        String demais = java.util.stream.IntStream.range(0, 61)
                .mapToObj(i -> "sku-" + i)
                .collect(java.util.stream.Collectors.joining(","));

        mockMvc.perform(get("/catalogo").param("skus", demais))
                .andExpect(status().isBadRequest());
    }

    @Test
    void o_historico_de_um_produto_tem_um_ponto_por_tabela() throws Exception {
        mockMvc.perform(get("/catalogo/112818-5/historico"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].precoBaseBrl").value(700.00))
                .andExpect(jsonPath("$[1].precoBaseBrl").value(757.75));
    }

    private void enviar(NovaImportacao nova) throws Exception {
        mockMvc.perform(post("/admin/importacoes")
                        .with(SecurityMockMvcRequestPostProcessors.jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(nova)))
                .andExpect(status().isCreated());
    }
}
