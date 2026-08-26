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

@RestController
@RequestMapping("/auth")
public class AutenticacaoController {

    private final UsuarioAdminRepository usuarios;
    private final PasswordEncoder senhas;
    private final GeradorDeToken tokens;

    public AutenticacaoController(
            UsuarioAdminRepository usuarios, PasswordEncoder senhas, GeradorDeToken tokens) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.tokens = tokens;
    }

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

    public record Credenciais(@NotBlank String email, @NotBlank String senha) {
    }

    public record Sessao(String token, Instant expiraEm) {
    }
}
