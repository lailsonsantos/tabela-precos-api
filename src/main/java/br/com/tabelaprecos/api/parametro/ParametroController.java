package br.com.tabelaprecos.api.parametro;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/parametros")
public class ParametroController {

    private final ParametroService parametros;

    public ParametroController(ParametroService parametros) {
        this.parametros = parametros;
    }

    @GetMapping
    public List<Ajuste> listar() {
        return parametros.todos().stream().map(Ajuste::de).toList();
    }

    @PutMapping("/{escopo}")
    public Ajuste ajustar(@PathVariable String escopo, @RequestBody @Valid NovoAjuste novo) {
        return Ajuste.de(parametros.ajustar(escopo, novo));
    }

    public record NovoAjuste(
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal taxaCartaoPct,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal jurosPct,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal descontoPct) {
    }

    public record Ajuste(
            String escopo,
            BigDecimal taxaCartaoPct,
            BigDecimal jurosPct,
            BigDecimal descontoPct,
            Instant atualizadoEm) {

        static Ajuste de(Parametro parametro) {
            return new Ajuste(
                    parametro.getEscopo(),
                    parametro.getTaxaCartaoPct(),
                    parametro.getJurosPct(),
                    parametro.getDescontoPct(),
                    parametro.getAtualizadoEm());
        }
    }
}
