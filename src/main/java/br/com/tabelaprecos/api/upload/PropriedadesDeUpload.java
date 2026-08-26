package br.com.tabelaprecos.api.upload;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param bucket para onde o navegador envia o arquivo; vazio desliga a rota
 * @param endpoint só para apontar ao LocalStack em desenvolvimento
 * @param validade quanto tempo a URL assinada dura
 */
@ConfigurationProperties("app.s3")
public record PropriedadesDeUpload(
        String bucket, String regiao, String endpoint, Duration validade) {

    public PropriedadesDeUpload {
        bucket = bucket == null ? "" : bucket.trim();
        regiao = regiao == null || regiao.isBlank() ? "us-east-1" : regiao.trim();
        endpoint = endpoint == null ? "" : endpoint.trim();
        validade = validade == null ? Duration.ofMinutes(15) : validade;
    }

    public boolean configurado() {
        return !bucket.isEmpty();
    }
}
