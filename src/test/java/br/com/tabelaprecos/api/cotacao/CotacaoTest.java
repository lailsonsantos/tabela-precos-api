package br.com.tabelaprecos.api.cotacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tabelaprecos.api.SuporteDeIntegracao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

class CotacaoTest extends SuporteDeIntegracao {

    @Test
    void exige_token() throws Exception {
        mockMvc.perform(get("/admin/cotacao")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void comeca_com_o_valor_que_estava_na_planilha() throws Exception {
        mockMvc.perform(get("/admin/cotacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorBrl").value(5.23));
    }

    @Test
    @WithMockUser
    void atualiza_e_guarda_quando_mudou() throws Exception {
        mockMvc.perform(put("/admin/cotacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valorBrl\": 5.4100}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorBrl").value(5.41))
                .andExpect(jsonPath("$.atualizadoEm").exists());

        mockMvc.perform(get("/admin/cotacao")).andExpect(jsonPath("$.valorBrl").value(5.41));
    }

    @Test
    @WithMockUser
    @DisplayName("cotação com a vírgula no lugar errado é recusada")
    void valor_absurdo_e_recusado() throws Exception {
        // 523 em vez de 5,23 multiplicaria a tabela inteira por cem.
        mockMvc.perform(put("/admin/cotacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valorBrl\": 523}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/admin/cotacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valorBrl\": 0}"))
                .andExpect(status().isBadRequest());
    }
}
