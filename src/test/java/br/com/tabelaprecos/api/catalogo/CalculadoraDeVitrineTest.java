package br.com.tabelaprecos.api.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tabelaprecos.api.parametro.Parametro;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Sem Spring e sem banco: é aritmética. */
class CalculadoraDeVitrineTest {

    private final CalculadoraDeVitrine calculadora = new CalculadoraDeVitrine();

    private static Parametro ajuste(String taxa, String juros, String desconto) {
        Parametro parametro = new Parametro("GLOBAL");
        parametro.ajustar(new BigDecimal(taxa), new BigDecimal(juros), new BigDecimal(desconto));
        return parametro;
    }

    @Test
    void sem_ajuste_o_preco_nao_muda() {
        PrecoDeVitrine vitrine =
                calculadora.aplicar(new BigDecimal("757.75"), ajuste("0", "0", "0"));

        assertThat(vitrine.precoFinalBrl()).isEqualByComparingTo("757.75");
        assertThat(vitrine.descontoBrl()).isEqualByComparingTo("0.00");
        assertThat(vitrine.acrescimosBrl()).isEqualByComparingTo("0.00");
    }

    @Test
    void desconto_sai_do_preco_base() {
        PrecoDeVitrine vitrine =
                calculadora.aplicar(new BigDecimal("757.75"), ajuste("0", "0", "0.10"));

        assertThat(vitrine.descontoBrl()).isEqualByComparingTo("75.78");
        assertThat(vitrine.precoFinalBrl()).isEqualByComparingTo("681.97");
        assertThat(vitrine.precoBaseBrl().subtract(vitrine.descontoBrl()))
                .as("o que aparece na tela tem de fechar")
                .isEqualByComparingTo(vitrine.precoFinalBrl());
    }

    @Test
    @DisplayName("o parcelamento incide sobre o valor já negociado, igual ao importador")
    void acrescimo_vem_depois_do_desconto() {
        PrecoDeVitrine vitrine =
                calculadora.aplicar(new BigDecimal("757.75"), ajuste("0.04", "0", "0.10"));

        // 757,75 - 10% = 681,97; 4% disso = 27,2788 -> 27,28
        assertThat(vitrine.acrescimosBrl()).isEqualByComparingTo("27.28");
        assertThat(vitrine.precoFinalBrl()).isEqualByComparingTo("709.25");

        BigDecimal seIncidisseSobreOCheio = new BigDecimal("757.75").multiply(new BigDecimal("0.04"));
        assertThat(seIncidisseSobreOCheio).isGreaterThan(vitrine.acrescimosBrl());
    }

    @Test
    void taxa_e_juros_somam() {
        PrecoDeVitrine vitrine =
                calculadora.aplicar(new BigDecimal("1000.00"), ajuste("0.03", "0.02", "0"));

        assertThat(vitrine.acrescimosBrl()).isEqualByComparingTo("50.00");
        assertThat(vitrine.precoFinalBrl()).isEqualByComparingTo("1050.00");
    }

    @Test
    void todo_valor_sai_com_duas_casas() {
        PrecoDeVitrine vitrine =
                calculadora.aplicar(new BigDecimal("333.33"), ajuste("0.0333", "0", "0.0777"));

        assertThat(vitrine.precoBaseBrl().scale()).isEqualTo(2);
        assertThat(vitrine.descontoBrl().scale()).isEqualTo(2);
        assertThat(vitrine.acrescimosBrl().scale()).isEqualTo(2);
        assertThat(vitrine.precoFinalBrl().scale()).isEqualTo(2);
    }
}
