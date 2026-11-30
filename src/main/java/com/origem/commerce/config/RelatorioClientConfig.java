package com.origem.commerce.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Cliente HTTP do backend principal para o serviço independente de relatórios. */
@Configuration
public class RelatorioClientConfig {

    @Bean
    public RestClient relatorioRestClient(
            @Value("${relatorio.service.url:http://localhost:8081}") String url,
            @Value("${relatorio.service.timeout-ms:60000}") long timeoutMs) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofMillis(timeoutMs));
        return RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }
}
