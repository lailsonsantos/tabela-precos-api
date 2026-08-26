package br.com.tabelaprecos.api.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador a partir de variáveis de ambiente.
 *
 * <p>Não vai por migration porque migration é versionada: um hash de senha ali
 * fica público para sempre e é o mesmo em toda instalação. Aqui a senha entra
 * pelo ambiente e só na primeira subida, quando a tabela ainda está vazia.
 */
@Component
public class SemeadorDeAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SemeadorDeAdmin.class);

    private final UsuarioAdminRepository usuarios;
    private final PasswordEncoder senhas;
    private final String email;
    private final String senha;

    public SemeadorDeAdmin(
            UsuarioAdminRepository usuarios,
            PasswordEncoder senhas,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.senha:}") String senha) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        if (usuarios.count() > 0) {
            return;
        }
        if (email.isBlank() || senha.isBlank()) {
            log.warn("Nenhum administrador cadastrado. Defina ADMIN_EMAIL e ADMIN_SENHA "
                    + "para criar o primeiro acesso; até lá, /admin fica inacessível.");
            return;
        }
        usuarios.save(new UsuarioAdmin(email.trim().toLowerCase(), senhas.encode(senha)));
        log.info("Administrador {} criado no primeiro acesso ao banco.", email);
    }
}
