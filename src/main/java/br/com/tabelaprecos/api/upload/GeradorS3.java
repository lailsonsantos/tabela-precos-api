package br.com.tabelaprecos.api.upload;

import java.net.URI;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * Assina a URL de verdade contra o S3.
 *
 * <p>O arquivo vai do navegador direto para o bucket, sem passar por esta
 * aplicação: uma planilha de quase um mega atravessando a API só para ser
 * repassada gasta memória e tempo à toa, e ainda faria a rota depender do
 * tamanho do upload.
 */
@Component
// Propriedade vazia conta como presente para @ConditionalOnProperty, então o
// bean subia mesmo sem bucket e só falhava na hora de assinar, pedindo
// credencial da AWS que ninguém configurou.
@ConditionalOnExpression("!'${app.s3.bucket:}'.isEmpty()")
public class GeradorS3 implements GeradorDeUrlAssinada {

    private final PropriedadesDeUpload propriedades;
    private final S3Presigner assinador;

    public GeradorS3(PropriedadesDeUpload propriedades) {
        this.propriedades = propriedades;
        S3Presigner.Builder construtor =
                S3Presigner.builder().region(Region.of(propriedades.regiao()));
        if (!propriedades.endpoint().isEmpty()) {
            // Endpoint próprio é sempre LocalStack ou compatível, e esses só
            // entendem o formato com o bucket no caminho, não no subdomínio.
            construtor.endpointOverride(URI.create(propriedades.endpoint()))
                    .serviceConfiguration(
                            S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        this.assinador = construtor.build();
    }

    @Override
    public UrlDeUpload paraEnviar(String chave) {
        PutObjectPresignRequest pedido = PutObjectPresignRequest.builder()
                .signatureDuration(propriedades.validade())
                .putObjectRequest(PutObjectRequest.builder()
                        .bucket(propriedades.bucket())
                        .key(chave)
                        .build())
                .build();

        return new UrlDeUpload(
                assinador.presignPutObject(pedido).url().toString(),
                chave,
                Instant.now().plus(propriedades.validade()));
    }
}
