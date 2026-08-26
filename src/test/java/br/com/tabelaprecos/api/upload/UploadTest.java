package br.com.tabelaprecos.api.upload;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

/**
 * Verificar que a rota devolve a chave certa não exige uma nuvem: o assinador
 * é substituído por um dublê. Quem assina de verdade só entra no caminho
 * quando existe bucket configurado.
 */
@Import(UploadTest.AssinadorFalso.class)
@WithMockUser
class UploadTest extends SuporteDeIntegracao {

    @TestConfiguration
    static class AssinadorFalso {

        @Bean
        GeradorDeUrlAssinada gerador() {
            return chave -> new UrlDeUpload(
                    "https://bucket.exemplo/" + chave + "?assinatura=falsa",
                    chave,
                    Instant.parse("2026-08-26T12:15:00Z"));
        }
    }

    @Test
    void devolve_url_assinada_para_o_navegador() throws Exception {
        mockMvc.perform(post("/admin/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeDoArquivo\": \"TABELA GERAL 25-08.xlsx\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.startsWith("https://")))
                .andExpect(jsonPath("$.chave").value(org.hamcrest.Matchers.matchesPattern(
                        "tabelas/\\d{4}-\\d{2}-\\d{2}/[0-9a-f-]{36}\\.xlsx")))
                .andExpect(jsonPath("$.expiraEm").exists());
    }

    @Test
    @DisplayName("o nome que o usuário mandou não vira caminho no bucket")
    void nome_malicioso_nao_escapa_da_pasta() throws Exception {
        String resposta = mockMvc.perform(post("/admin/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeDoArquivo\": \"../../etc/senha.xlsx\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.assertj.core.api.Assertions.assertThat(resposta)
                .doesNotContain("..")
                .doesNotContain("etc/senha");
    }

    @Test
    void recusa_arquivo_que_nao_e_planilha() throws Exception {
        mockMvc.perform(post("/admin/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeDoArquivo\": \"tabela.pdf\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recusa_pedido_sem_nome() throws Exception {
        mockMvc.perform(post("/admin/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeDoArquivo\": \"\"}"))
                .andExpect(status().isBadRequest());
    }
}
