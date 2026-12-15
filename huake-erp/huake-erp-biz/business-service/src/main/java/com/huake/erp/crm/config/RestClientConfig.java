package com.huake.erp.crm.config;

import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.RestClients;
import org.springframework.data.elasticsearch.config.AbstractElasticsearchConfiguration;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;

/**
 * ES的配置类
 *
 * @author lwk
 * @date 2025/02/07
 */
@Configuration
@ConditionalOnProperty(name = "huake.elasticsearch.enabled", havingValue = "true")
public class RestClientConfig extends AbstractElasticsearchConfiguration {
    @Value("${huake.elasticsearch.host}")
    private String host;
    @Value("${huake.elasticsearch.port}")
    private int port;
    @Value("${huake.elasticsearch.username}")
    private String username;
    @Value("${huake.elasticsearch.password}")
    private String password;

    @Override
    public RestHighLevelClient elasticsearchClient() {
        ClientConfiguration configuration = ClientConfiguration.builder()
                .connectedTo(host + ":" + port)
                .withBasicAuth(username, password)
                .withConnectTimeout(10000)
                .withSocketTimeout(30000)
                .build();
        return RestClients.create(configuration).rest();
    }


    @Bean
    public ElasticsearchRestTemplate elasticsearchRestTemplate(RestHighLevelClient elasticsearchClient) {
        return new ElasticsearchRestTemplate(elasticsearchClient);
    }

}
