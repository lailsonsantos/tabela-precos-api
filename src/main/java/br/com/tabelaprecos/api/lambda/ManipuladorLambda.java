package br.com.tabelaprecos.api.lambda;

import br.com.tabelaprecos.api.TabelaPrecosApiApplication;
import com.amazonaws.serverless.exceptions.ContainerInitializationException;
import com.amazonaws.serverless.proxy.model.AwsProxyResponse;
import com.amazonaws.serverless.proxy.model.HttpApiV2ProxyRequest;
import com.amazonaws.serverless.proxy.spring.SpringBootLambdaContainerHandler;
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Ponto de entrada quando a API roda como função Lambda.
 *
 * <p>É o que torna a conta possível: o free tier de Lambda não expira, então a
 * API sai por zero, enquanto um contêiner sempre ligado passaria de vinte e
 * cinco dólares por mês. O preço é a partida a frio, que o SnapStart corta
 * tirando um retrato da JVM já inicializada.
 *
 * <p>O contêiner é montado no bloco estático de propósito: o que acontece
 * fora do handler entra no retrato do SnapStart e some do tempo de resposta.
 */
public class ManipuladorLambda implements RequestStreamHandler {

    private static final SpringBootLambdaContainerHandler<HttpApiV2ProxyRequest, AwsProxyResponse>
            CONTAINER;

    static {
        try {
            CONTAINER = SpringBootLambdaContainerHandler.getHttpApiV2ProxyHandler(
                    TabelaPrecosApiApplication.class);
        } catch (ContainerInitializationException e) {
            // Sem aplicação não há o que responder: falhar aqui aparece no log
            // de inicialização, e não como erro misterioso na primeira chamada.
            throw new IllegalStateException("Falha ao iniciar a aplicação na Lambda", e);
        }
    }

    @Override
    public void handleRequest(InputStream entrada, OutputStream saida, Context contexto)
            throws IOException {
        CONTAINER.proxyStream(entrada, saida, contexto);
    }
}
