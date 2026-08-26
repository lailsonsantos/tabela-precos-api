package br.com.tabelaprecos.api.seguranca;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Troca e-mail e senha por um token.
 *
 * <p>É a única rota que aceita senha. Todo o resto da área de administração
 * trabalha com o token, que expira — senha em cabeçalho de requisição vira
 * senha em log de servidor.
 */
@RestController
@RequestMapping("/auth")
public class AutenticacaoController {

    private final UsuarioAdminRepository usuarios;
    private final PasswordEncoder senhas;
    private final GeradorDeToken tokens;

    /**
     * @param usuarios de onde vem o hash da senha
     * @param senhas comparador de BCrypt
     * @param tokens emissor do JWT
     */
    public AutenticacaoController(
            UsuarioAdminRepository usuarios, PasswordEncoder senhas, GeradorDeToken tokens) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.tokens = tokens;
    }

    /**
     * @param credenciais e-mail e senha do administrador
     * @return o token e quando ele expira
     * @throws org.springframework.web.server.ResponseStatusException 401 em
     *     qualquer falha, com a mesma mensagem para senha errada e e-mail
     *     inexistente
     */
    @PostMapping("/login")
    public Sessao entrar(@RequestBody @jakarta.validation.Valid Credenciais credenciais) {
        UsuarioAdmin usuario = usuarios.findByEmail(credenciais.email().trim().toLowerCase())
                .orElseThrow(AutenticacaoController::recusar);

        if (!senhas.matches(credenciais.senha(), usuario.getSenhaHash())) {
            throw recusar();
        }

        GeradorDeToken.TokenEmitido emitido = tokens.para(usuario.getEmail());
        return new Sessao(emitido.token(), emitido.expiraEm());
    }

    /**
     * A mesma resposta para e-mail inexistente e senha errada: distinguir os
     * dois entrega a lista de quem tem conta.
     */
    private static ResponseStatusException recusar() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }

    /**
     * @param email do administrador, comparado sem diferenciar maiúsculas
     * @param senha em texto puro; só existe nesta requisição
     */
    public record Credenciais(@NotBlank String email, @NotBlank String senha) {
    }

    /**
     * @param token JWT assinado, para o cabeçalho Authorization
     * @param expiraEm depois disso, é preciso entrar de novo
     */
    public record Sessao(String token, Instant expiraEm) {
    }
}
