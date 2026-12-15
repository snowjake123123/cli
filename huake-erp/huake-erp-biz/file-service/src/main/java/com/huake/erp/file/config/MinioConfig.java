package com.huake.erp.file.config;

import com.huake.erp.file.client.PearlMinioClient;
import io.minio.MinioClient;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * minio配置
 *
 * @author xiaokang
 * @since 2023-11-17
 */
@Configuration
@Getter
@Setter
public class MinioConfig {

    @Bean
    public MinioClient minioClient() {
        MinioClient minioClient = MinioClient.builder()
                .endpoint(FileConfig.MINIO_URL)
                .credentials(FileConfig.MINIO_ACCESS_KEY, FileConfig.MINIO_SECRET_KEY)
                .build();
        return new PearlMinioClient(minioClient);
    }

}
