package br.com.tabelaprecos.api.seguranca;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Quem entra onde.
 *
 * <p>A ordem das regras importa: elas são avaliadas de cima para baixo e a
 * primeira que casa decide. Por isso {@code anyRequest().denyAll()} fica por
 * último — ele é a rede embaixo do trapézio, não a regra principal.
 */
@Configuration
public class ConfiguracaoDeSeguranca {

    /** Instanciada pelo Spring. */
    public ConfiguracaoDeSeguranca() {
    }

    private static final String ALGORITMO = "HmacSHA256";

    /**
     * @param http construtor da cadeia de filtros
     * @return a cadeia, com a vitrine aberta e o resto fechado
     * @throws Exception se a configuração for inválida, o que derruba a
     *     aplicação na subida em vez de deixar rota exposta
     */
    @Bean
    SecurityFilterChain filtro(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                // API sem sessão e sem formulário: não há cookie para um site
                // de terceiros forjar, então CSRF não se aplica.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/catalogo/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/admin/**").authenticated()
                        // Rota nova nasce fechada: liberar é uma decisão, não
                        // um esquecimento.
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .build();
    }

    /**
     * O nome deste bean importa: o Spring Security procura por
     * {@code corsConfigurationSource} pelo nome, não pelo tipo. Com qualquer
     * outro nome o filtro de CORS não é instalado, a requisição de preflight
     * cai na regra que nega tudo e o navegador recebe 403 — sem nenhuma pista
     * de que o problema era o nome de um bean.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(PropriedadesCors propriedades) {
        CorsConfiguration regra = new CorsConfiguration();
        regra.setAllowedOrigins(propriedades.origens());
        regra.setAllowedMethods(List.of("GET", "POST", "PUT", "OPTIONS"));
        regra.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        // O token vai no cabeçalho Authorization, não em cookie: sem
        // credenciais, uma origem esquecida na lista não vira sessão alheia.
        regra.setAllowCredentials(false);
        regra.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource origem = new UrlBasedCorsConfigurationSource();
        origem.registerCorsConfiguration("/**", regra);
        return origem;
    }

    @Bean
    PasswordEncoder codificadorDeSenha() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtEncoder codificadorDeToken(PropriedadesJwt propriedades) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave(propriedades)));
    }

    @Bean
    JwtDecoder decodificadorDeToken(PropriedadesJwt propriedades) {
        return NimbusJwtDecoder.withSecretKey(chave(propriedades)).build();
    }

    private static SecretKeySpec chave(PropriedadesJwt propriedades) {
        return new SecretKeySpec(propriedades.segredo().getBytes(StandardCharsets.UTF_8), ALGORITMO);
    }
}
