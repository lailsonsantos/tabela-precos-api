package br.com.tabelaprecos.api.upload;

/**
 * Assina uma URL de escrita no S3.
 *
 * <p>É uma interface porque o teste não precisa de uma nuvem para verificar
 * que a rota devolve a chave certa e recusa nome de arquivo inválido.
 */
public interface GeradorDeUrlAssinada {

    UrlDeUpload paraEnviar(String chave);
}
