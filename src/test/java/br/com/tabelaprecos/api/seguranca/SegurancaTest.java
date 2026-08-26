package br.com.tabelaprecos.api.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SegurancaTest extends SuporteDeIntegracao {

    @Test
    void o_catalogo_dispensa_login() throws Exception {
        mockMvc.perform(get("/catalogo")).andExpect(status().isOk());
    }

    @Test
    void a_area_de_admin_exige_token() throws Exception {
        mockMvc.perform(get("/admin/parametros")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/importacoes").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void token_invalido_nao_abre_a_porta() throws Exception {
        mockMvc.perform(get("/admin/parametros").header("Authorization", "Bearer nao-e-um-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_correto_devolve_token_que_abre_a_area_de_admin() throws Exception {
        String resposta = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(EMAIL_ADMIN, SENHA_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiraEm").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode corpo = json.readTree(resposta);
        String token = corpo.get("token").asText();
        assertThat(token).isNotBlank();

        mockMvc.perform(get("/admin/parametros").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("e-mail inexistente e senha errada dão a mesma resposta")
    void a_recusa_nao_revela_quem_tem_conta() throws Exception {
        String senhaErrada = mensagemDe(EMAIL_ADMIN, "outra-senha");
        String emailInexistente = mensagemDe("ninguem@teste.local", SENHA_ADMIN);

        assertThat(senhaErrada).isEqualTo(emailInexistente);
    }

    @Test
    void login_sem_senha_e_recusado_na_validacao() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@teste.local", "senha": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("o front liberado consegue chamar a API do navegador")
    void origem_conhecida_recebe_permissao() throws Exception {
        mockMvc.perform(options("/catalogo")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    @DisplayName("origem desconhecida não recebe permissão")
    void origem_estranha_e_barrada() throws Exception {
        mockMvc.perform(options("/catalogo")
                        .header("Origin", "https://site-qualquer.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("rota que ninguém liberou nasce fechada")
    void rota_desconhecida_e_negada() throws Exception {
        mockMvc.perform(get("/qualquer-coisa")).andExpect(status().isUnauthorized());
    }

    private String mensagemDe(String email, String senha) throws Exception {
        return mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(email, senha)))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
