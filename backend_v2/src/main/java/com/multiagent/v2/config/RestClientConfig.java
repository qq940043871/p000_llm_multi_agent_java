package com.multiagent.v2.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        // 使用简单的 HTTP Client，配置长超时
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(120000); // 2分钟连接超时
        requestFactory.setReadTimeout(600000); // 10分钟读超时

        return RestClient.builder()
                .requestFactory(requestFactory);
    }
}
