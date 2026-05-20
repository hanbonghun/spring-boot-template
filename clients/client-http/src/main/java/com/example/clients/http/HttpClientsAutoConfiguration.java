package com.example.clients.http;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@AutoConfiguration
public class HttpClientsAutoConfiguration {

    @Bean
    public SampleApi sampleApi() {
        RestClient client = RestClient.builder().baseUrl("https://httpbin.org").build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(SampleApi.class);
    }
}
