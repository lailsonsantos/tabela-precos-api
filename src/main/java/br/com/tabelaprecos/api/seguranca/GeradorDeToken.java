package br.com.tabelaprecos.api.seguranca;

import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;

/**
 * Emite os tokens da área de administração.
 *
 * <p>O token é assinado com HMAC e um segredo compartilhado, e não com par de
 * chaves: quem valida é a mesma aplicação que emite, então chave pública não
 * resolveria problema nenhum e traria um par para administrar.
 */
@Service
public class GeradorDeToken {

    private final JwtEncoder codificador;
    private final Duration validade;

    /**
     * @param codificador assinador configurado com o segredo da aplicação
     * @param propriedades de onde sai quanto tempo o token dura
     */
    public GeradorDeToken(JwtEncoder codificador, PropriedadesJwt propriedades) {
        this.codificador = codificador;
        this.validade = Duration.ofMinutes(propriedades.validadeMinutos());
    }

    /**
     * @param email vira o {@code subject} do token, e é como o resto da
     *     aplicação sabe quem está falando
     * @return o token pronto para o cabeçalho Authorization
     */
    public TokenEmitido para(String email) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(validade);

        JwtClaimsSet dados = JwtClaimsSet.builder()
                .issuer("tabela-precos-api")
                .subject(email)
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .build();

        String token = codificador
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), dados))
                .getTokenValue();

        return new TokenEmitido(token, expiraEm);
    }

    /**
     * @param token JWT já assinado e serializado
     * @param expiraEm instante em que ele deixa de valer
     */
    public record TokenEmitido(String token, Instant expiraEm) {
    }
}
