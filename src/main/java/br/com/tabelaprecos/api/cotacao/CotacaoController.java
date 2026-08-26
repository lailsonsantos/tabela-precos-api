package br.com.tabelaprecos.api.cotacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/cotacao")
public class CotacaoController {

    private final CotacaoRepository cotacoes;

    /** @param cotacoes repositório da tabela de uma linha só. */
    public CotacaoController(CotacaoRepository cotacoes) {
        this.cotacoes = cotacoes;
    }

    /**
     * @return a cotação em vigor; é o que o importador consulta antes de
     *     calcular a tabela do dia
     */
    @GetMapping
    @Transactional(readOnly = true)
    public Valor atual() {
        return Valor.de(unica());
    }

    /**
     * Troca a cotação. Vale a partir da próxima importação.
     *
     * @param nova o valor novo, entre 0,01 e 100
     * @return a cotação já gravada, com a hora da mudança
     */
    @PutMapping
    @Transactional
    public Valor atualizar(@RequestBody @Valid NovaCotacao nova) {
        Cotacao cotacao = unica();
        cotacao.atualizar(nova.valorBrl());
        return Valor.de(cotacoes.save(cotacao));
    }

    private Cotacao unica() {
        List<Cotacao> encontradas = cotacoes.findAll();
        if (encontradas.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "nenhuma cotação cadastrada");
        }
        return encontradas.get(0);
    }

    /**
     * O limite de 100 não é burocracia: uma cotação digitada com a vírgula no
     * lugar errado multiplica a tabela inteira por dez e vai para o cliente.
     */
    public record NovaCotacao(
            @NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal valorBrl) {
    }

    /**
     * @param valorBrl quantos reais vale um dólar
     * @param atualizadoEm quando esse valor passou a valer
     */
    public record Valor(BigDecimal valorBrl, Instant atualizadoEm) {

        static Valor de(Cotacao cotacao) {
            return new Valor(cotacao.getValorBrl(), cotacao.getAtualizadoEm());
        }
    }
}
