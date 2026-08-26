package br.com.tabelaprecos.api.upload;

import java.time.Instant;

/** O que o navegador precisa para mandar o arquivo direto ao S3. */
public record UrlDeUpload(String url, String chave, Instant expiraEm) {
}
