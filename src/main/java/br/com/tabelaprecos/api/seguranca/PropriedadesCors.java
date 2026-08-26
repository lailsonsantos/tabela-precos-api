package br.com.tabelaprecos.api.seguranca;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * De onde o navegador tem permissão de chamar a API.
 *
 * <p>Lista explícita, e não {@code *}: a vitrine é pública, mas as rotas de
 * administração respondem no mesmo host, e liberar qualquer origem transforma
 * qualquer página aberta pelo administrador em cliente da área protegida.
 */
@ConfigurationProperties("app.cors")
public record PropriedadesCors(List<String> origens) {

    public PropriedadesCors {
        origens = origens == null ? List.of() : List.copyOf(origens);
        if (origens.contains("*")) {
            throw new IllegalStateException(
                    "app.cors.origens não aceita '*'; liste os endereços do front");
        }
    }
}
