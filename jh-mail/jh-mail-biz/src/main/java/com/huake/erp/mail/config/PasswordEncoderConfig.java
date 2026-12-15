package com.huake.erp.mail.config;

import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Data
@Configuration
@ConfigurationProperties(prefix = "security.rsa")
@EnableConfigurationProperties
public class PasswordEncoderConfig {

    private String publicKey;

    private String privateKey;


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new HuakePasswordEncoder(privateKey, publicKey);
    }
}
