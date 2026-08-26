package br.com.tabelaprecos.api.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Segredo de assinatura do token.
 *
 * <p>Sem valor padrão de propósito: o repositório é público, e um segredo com
 * padrão é um segredo que chega em produção sem ninguém notar. A aplicação se
 * recusa a subir sem ele.
 */
@ConfigurationProperties("app.jwt")
public record PropriedadesJwt(String segredo, int validadeMinutos) {

    private static final int TAMANHO_MINIMO = 32;

    public PropriedadesJwt {
        if (segredo == null || segredo.length() < TAMANHO_MINIMO) {
            throw new IllegalStateException(
                    "Defina a variável de ambiente JWT_SEGREDO com pelo menos "
                            + TAMANHO_MINIMO
                            + " caracteres antes de subir a aplicação.");
        }
        if (validadeMinutos <= 0) {
            throw new IllegalStateException("JWT_VALIDADE_MINUTOS precisa ser positivo");
        }
    }
}
