package br.com.tabelaprecos.api.seguranca;

import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;

@Service
public class GeradorDeToken {

    private final JwtEncoder codificador;
    private final Duration validade;

    public GeradorDeToken(JwtEncoder codificador, PropriedadesJwt propriedades) {
        this.codificador = codificador;
        this.validade = Duration.ofMinutes(propriedades.validadeMinutos());
    }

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

    public record TokenEmitido(String token, Instant expiraEm) {
    }
}
