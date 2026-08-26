package br.com.tabelaprecos.api.parametro;

import br.com.tabelaprecos.api.parametro.ParametroController.NovoAjuste;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParametroService {

    private final ParametroRepository parametros;

    public ParametroService(ParametroRepository parametros) {
        this.parametros = parametros;
    }

    @Transactional(readOnly = true)
    public List<Parametro> todos() {
        return parametros.findAll();
    }

    /** Escopo que ainda não existe é criado na hora do primeiro ajuste. */
    @Transactional
    public Parametro ajustar(String escopo, NovoAjuste novo) {
        Parametro parametro = parametros.findByEscopo(escopo)
                .orElseGet(() -> parametros.save(new Parametro(escopo)));

        parametro.ajustar(novo.taxaCartaoPct(), novo.jurosPct(), novo.descontoPct());
        return parametros.save(parametro);
    }
}
