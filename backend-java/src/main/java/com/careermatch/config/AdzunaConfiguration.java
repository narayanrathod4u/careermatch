package com.careermatch.config;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AdzunaProperties.class)
public class AdzunaConfiguration {

    @Bean
    RestClient adzunaRestClient(RestClient.Builder builder) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(java.util.Objects.requireNonNull(Duration.ofSeconds(6)));
        return builder.requestFactory(requestFactory).build();
    }

    @Bean(destroyMethod = "close")
    ExecutorService adzunaExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
