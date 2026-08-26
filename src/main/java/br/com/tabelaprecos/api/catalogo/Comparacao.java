package br.com.tabelaprecos.api.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * O que mudou entre duas tabelas.
 *
 * <p>É o motivo de guardar um retrato por dia: sem isso, a pergunta "o que
 * subiu desde a semana passada" só se responde comparando dois arquivos do
 * Excel na mão.
 */
public record Comparacao(
        LocalDate de,
        LocalDate para,
        List<ItemComparado> entraram,
        List<ItemComparado> sairam,
        List<ItemComparado> mudaram) {

    /**
     * @return quantas linhas a comparação tem no total, para a tela decidir se
     *     vale a pena mostrar alguma coisa
     */
    public int totalDeMudancas() {
        return entraram.size() + sairam.size() + mudaram.size();
    }
}
