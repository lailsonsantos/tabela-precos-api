package br.com.tabelaprecos.api.upload;

import java.time.Instant;

/**
 * O que o navegador precisa para mandar o arquivo direto ao S3.
 *
 * @param url endereço assinado, válido para um PUT e nada mais
 * @param chave onde o objeto vai cair no bucket; é o que o evento do S3 vai
 *     entregar ao importador
 * @param expiraEm depois disso o S3 recusa a assinatura
 */
public record UrlDeUpload(String url, String chave, Instant expiraEm) {
}
