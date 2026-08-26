package br.com.tabelaprecos.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TabelaPrecosApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TabelaPrecosApiApplication.class, args);
    }
}
