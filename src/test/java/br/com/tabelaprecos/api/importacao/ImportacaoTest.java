package br.com.tabelaprecos.api.importacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

@WithMockUser
class ImportacaoTest extends SuporteDeIntegracao {

    @Test
    void grava_produto_e_preco_do_dia() throws Exception {
        mockMvc.perform(post("/admin/importacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(importacaoCom(
                                DIA,
                                item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "757.75"),
                                item("112819-2", "IPHONE 16 PRO", "BRANCO", "APPLE LACRADO", "1142.68")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itens").value(2))
                .andExpect(jsonPath("$.produtosNovos").value(2))
                .andExpect(jsonPath("$.linhasIgnoradas").value(2));

        assertThat(produtos.count()).isEqualTo(2);
        assertThat(precos.count()).isEqualTo(2);
        assertThat(produtos.findBySku("112818-5")).get()
                .satisfies(produto -> assertThat(produto.getNomeExibicao())
                        .isEqualTo("APPLE IPHONE 16 128GB PRETO"));
    }

    @Test
    @DisplayName("reimportar o mesmo dia corrige o retrato em vez de duplicar")
    void reimportacao_do_mesmo_dia_e_idempotente() throws Exception {
        enviar(importacaoCom(DIA, item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "757.75")));
        enviar(importacaoCom(DIA, item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "800.00")));

        assertThat(produtos.count()).isEqualTo(1);
        assertThat(precos.count()).isEqualTo(1);
        assertThat(precos.findAll().get(0).getPrecoBaseBrl()).isEqualByComparingTo("800.00");
        assertThat(importacoes.count()).as("as duas importações ficam registradas").isEqualTo(2);
    }

    @Test
    void dias_diferentes_viram_duas_linhas_de_historico() throws Exception {
        enviar(importacaoCom(DIA, item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "757.75")));
        enviar(importacaoCom(
                DIA.plusDays(1), item("112818-5", "IPHONE 16", "PRETO", "APPLE LACRADO", "790.00")));

        assertThat(produtos.count()).isEqualTo(1);
        assertThat(precos.count()).isEqualTo(2);
    }

    @Test
    void custo_negativo_e_recusado_antes_de_chegar_ao_banco() throws Exception {
        NovaImportacao.ItemImportado invalido = new NovaImportacao.ItemImportado(
                "112818-5", "linha crua", "APPLE", "CELULAR", "IPHONE 16", "128GB", "8GB",
                "PRETO", null, "APPLE LACRADO",
                new BigDecimal("-1.00"), new BigDecimal("0.07"),
                new BigDecimal("60.00"), new BigDecimal("757.75"));

        mockMvc.perform(post("/admin/importacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(importacaoCom(DIA, invalido))))
                .andExpect(status().isBadRequest());

        assertThat(produtos.count()).isZero();
        assertThat(importacoes.count()).isZero();
    }

    @Test
    void importacao_sem_item_e_recusada() throws Exception {
        NovaImportacao vazia = new NovaImportacao(
                "vazio.xlsx", LocalDate.of(2026, 8, 25), COTACAO, 0, 0, java.util.List.of());

        mockMvc.perform(post("/admin/importacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(vazia)))
                .andExpect(status().isBadRequest());
    }

    private void enviar(NovaImportacao nova) throws Exception {
        mockMvc.perform(post("/admin/importacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(nova)))
                .andExpect(status().isCreated());
    }
}
