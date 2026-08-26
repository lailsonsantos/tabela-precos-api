package br.com.tabelaprecos.api.upload;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Devolve ao navegador uma URL assinada para o arquivo ir direto ao S3.
 *
 * <p>A API não abre o Excel em momento nenhum. Quem lê é o importador,
 * acordado pelo evento que o próprio S3 dispara quando o objeto aparece.
 */
@RestController
@RequestMapping("/admin/uploads")
public class UploadController {

    private static final String EXTENSAO = ".xlsx";

    private final Optional<GeradorDeUrlAssinada> gerador;

    public UploadController(Optional<GeradorDeUrlAssinada> gerador) {
        this.gerador = gerador;
    }

    @PostMapping
    public UrlDeUpload pedir(@RequestBody @Valid Pedido pedido) {
        GeradorDeUrlAssinada assinador = gerador.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Envio de arquivo indisponível: configure app.s3.bucket."));

        return assinador.paraEnviar(chavePara(pedido.nomeDoArquivo()));
    }

    /**
     * O nome que o usuário mandou nunca vira caminho no bucket: só a extensão
     * é aproveitada. Nome de arquivo é entrada de usuário, e caminho montado a
     * partir dele é como se escreve por cima do objeto de outra pessoa.
     */
    private static String chavePara(String nomeDoArquivo) {
        if (!nomeDoArquivo.toLowerCase(Locale.ROOT).endsWith(EXTENSAO)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "só arquivos " + EXTENSAO + " são aceitos");
        }
        return "tabelas/%s/%s%s".formatted(LocalDate.now(), UUID.randomUUID(), EXTENSAO);
    }

    public record Pedido(@NotBlank String nomeDoArquivo) {
    }
}
