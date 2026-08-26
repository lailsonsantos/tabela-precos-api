package br.com.tabelaprecos.api.upload;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

/** Sem bucket configurado a aplicação sobe inteira; só o upload fica fora. */
@WithMockUser
class UploadDesligadoTest extends SuporteDeIntegracao {

    @Test
    @DisplayName("sem bucket, a rota explica o que falta em vez de estourar")
    void responde_indisponivel_com_instrucao() throws Exception {
        mockMvc.perform(post("/admin/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeDoArquivo\": \"tabela.xlsx\"}"))
                .andExpect(status().isServiceUnavailable())
                // O MockMvc não renderiza a página de erro: a explicação fica
                // no motivo do sendError, não no corpo.
                .andExpect(result -> org.assertj.core.api.Assertions
                        .assertThat(result.getResponse().getErrorMessage())
                        .contains("app.s3.bucket"));
    }
}
