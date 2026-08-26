package br.com.tabelaprecos.api.catalogo;

import br.com.tabelaprecos.api.parametro.Parametro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * Aplica os ajustes comerciais sobre o preço que o importador já gravou.
 *
 * <p>A conta do fornecedor — dólar, markup e frete — não se repete aqui: ela
 * chegou pronta em {@code preco_base_brl}. O que esta classe faz é só o que
 * pode mudar sem reimportar nada.
 *
 * <p>A ordem é a mesma do importador e precisa continuar sendo: desconto sai
 * do preço base, e o parcelamento incide sobre o valor já negociado. Inverter
 * aqui faria a vitrine discordar da tabela que gerou o preço.
 */
@Component
public class CalculadoraDeVitrine {

    /** Instanciada pelo Spring; não guarda estado. */
    public CalculadoraDeVitrine() {
    }

    private static final int CENTAVOS = 2;

    /**
     * Aplica desconto e acréscimos sobre o preço que o importador gravou.
     *
     * @param precoBase preço de tabela, já com dólar, markup e frete
     * @param ajuste percentuais em vigor para o escopo do produto
     * @return a conta aberta, com as parcelas fechando com o total
     */
    public PrecoDeVitrine aplicar(BigDecimal precoBase, Parametro ajuste) {
        // Desconto e acréscimo viram centavo antes de entrar na soma, e o
        // total sai das parcelas já arredondadas. Quem olha a tela confere a
        // conta de cabeça: se preço menos desconto não fechar com o total, o
        // cliente encontra o centavo que falta antes de você.
        BigDecimal base = centavos(precoBase);
        BigDecimal desconto = centavos(base.multiply(ajuste.getDescontoPct()));
        BigDecimal comDesconto = base.subtract(desconto);
        BigDecimal acrescimos =
                centavos(comDesconto.multiply(ajuste.getTaxaCartaoPct().add(ajuste.getJurosPct())));

        return new PrecoDeVitrine(base, desconto, acrescimos, comDesconto.add(acrescimos));
    }

    private static BigDecimal centavos(BigDecimal valor) {
        return valor.setScale(CENTAVOS, RoundingMode.HALF_UP);
    }
}
