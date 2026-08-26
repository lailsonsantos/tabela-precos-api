package br.com.tabelaprecos.api.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import br.com.tabelaprecos.api.importacao.NovaImportacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

class CatalogoTest extends SuporteDeIntegracao {

    @BeforeEach
    void popular() throws Exception {
        enviar(importacaoCom(
                DIA.minusDays(7),
                item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "700.00")));
        enviar(importacaoCom(
                DIA,
                item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "757.75"),
                item("126343-5", "IPHONE 16 PRO", "BRANCO", "APPLE LACRADO", "1142.68"),
                item("132550-8", "GALAXY A07", "AZUL", "SAMSUNG E MOTOROLA", "687.54")));
    }

    @Test
    void a_vitrine_e_publica_e_mostra_a_tabela_mais_recente() throws Exception {
        mockMvc.perform(get("/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].precoBrl").value(687.54))
                .andExpect(jsonPath("$.content[0].atualizadoEm").value(DIA.toString()));
    }

    @Test
    @DisplayName("nem custo, nem markup, nem a descrição crua chegam ao navegador")
    void o_json_publico_nao_vaza_a_margem() throws Exception {
        String corpo = mockMvc.perform(get("/catalogo"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(corpo)
                .doesNotContain("custo")
                .doesNotContain("markup")
                .doesNotContain("descricaoRaw")
                .doesNotContain("cotacao")
                .doesNotContain("/UNI")
                .contains("APPLE IPHONE 16 128GB PRETO");
    }

    @Test
    void filtra_por_categoria_por_marca_e_por_busca() throws Exception {
        mockMvc.perform(get("/catalogo").param("categoria", "SAMSUNG E MOTOROLA"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("132550-8"));

        mockMvc.perform(get("/catalogo").param("marca", "APPLE"))
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/catalogo").param("busca", "pro"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("126343-5"));
    }

    @Test
    void os_filtros_saem_da_tabela_do_dia() throws Exception {
        mockMvc.perform(get("/catalogo/filtros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataReferencia").value(DIA.toString()))
                .andExpect(jsonPath("$.categorias.length()").value(2))
                .andExpect(jsonPath("$.categorias[0]").value("APPLE LACRADO"))
                .andExpect(jsonPath("$.marcas.length()").value(1))
                .andExpect(jsonPath("$.marcas[0]").value("APPLE"));
    }

    @Test
    void ordena_por_preco_nos_dois_sentidos_e_por_nome() throws Exception {
        mockMvc.perform(get("/catalogo").param("ordem", "preco_asc"))
                .andExpect(jsonPath("$.content[0].sku").value("132550-8"));
        mockMvc.perform(get("/catalogo").param("ordem", "preco_desc"))
                .andExpect(jsonPath("$.content[0].sku").value("126343-5"));
        mockMvc.perform(get("/catalogo").param("ordem", "nome"))
                .andExpect(jsonPath("$.content[0].nome").value("APPLE GALAXY A07 128GB AZUL"));
    }

    @Test
    @DisplayName("ordem fora da lista é recusada, para ninguém ordenar por custo")
    void ordem_desconhecida_e_recusada() throws Exception {
        mockMvc.perform(get("/catalogo").param("ordem", "custoUsd"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtros_de_catalogo_vazio_nao_quebram() throws Exception {
        precos.deleteAllInBatch();
        produtos.deleteAllInBatch();

        mockMvc.perform(get("/catalogo/filtros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorias.length()").value(0));
    }

    @Test
    void tamanho_de_pagina_absurdo_e_recusado() throws Exception {
        mockMvc.perform(get("/catalogo").param("tamanho", "5000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("mudar o desconto muda a vitrine sem tocar no histórico")
    void desconto_afeta_a_vitrine_e_nao_o_historico() throws Exception {
        mockMvc.perform(put("/admin/parametros/GLOBAL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"taxaCartaoPct": 0, "jurosPct": 0, "descontoPct": 0.10}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/catalogo").param("busca", "IPHONE 16 128GB PRETO"))
                .andExpect(jsonPath("$.content[0].precoBrl").value(681.97))
                .andExpect(jsonPath("$.content[0].precoSemDescontoBrl").value(757.75));

        mockMvc.perform(get("/catalogo/112818-5/historico"))
                .andExpect(jsonPath("$[1].precoBaseBrl").value(757.75));
    }

    @Test
    @WithMockUser
    void parametro_por_categoria_ganha_do_global() throws Exception {
        mockMvc.perform(put("/admin/parametros/GLOBAL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"taxaCartaoPct": 0, "jurosPct": 0, "descontoPct": 0.50}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(put("/admin/parametros/SAMSUNG E MOTOROLA")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"taxaCartaoPct": 0, "jurosPct": 0, "descontoPct": 0}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/catalogo").param("categoria", "SAMSUNG E MOTOROLA"))
                .andExpect(jsonPath("$.content[0].precoBrl").value(687.54));
        // 757,75 com 50% de desconto: o meio centavo vai para o desconto
        // (378,88), então o cliente paga 378,87.
        mockMvc.perform(get("/catalogo").param("categoria", "APPLE LACRADO"))
                .andExpect(jsonPath("$.content[0].precoBrl").value(378.87));
    }

    @Test
    void o_historico_vem_em_ordem_e_e_publico() throws Exception {
        mockMvc.perform(get("/catalogo/112818-5/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].data").value(DIA.minusDays(7).toString()))
                .andExpect(jsonPath("$[0].precoBaseBrl").value(700.00))
                .andExpect(jsonPath("$[1].data").value(DIA.toString()));
    }

    @Test
    void historico_de_sku_inexistente_da_404() throws Exception {
        mockMvc.perform(get("/catalogo/000000-0/historico")).andExpect(status().isNotFound());
    }

    @Test
    void catalogo_vazio_nao_quebra() throws Exception {
        precos.deleteAllInBatch();
        produtos.deleteAllInBatch();

        mockMvc.perform(get("/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // O pós-processador jwt() autentica a requisição; @WithMockUser não valeria
    // aqui, porque só se aplica a método de teste.
    private void enviar(NovaImportacao nova) throws Exception {
        mockMvc.perform(post("/admin/importacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(nova))
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.jwt()))
                .andExpect(status().isCreated());
    }
}
