package com.huake.erp.common.redis.config;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.exception.RedisClientException;
import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.Codec;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.ClusterServersConfig;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * @author xiaokang
 * @since 2023-03-21
 */
@Slf4j
@Configuration
public class RedissonConfig {

    @Resource
    private RedisProperties properties;

    /**
     * redisson客户端
     *
     * @return #{@link RedissonClient}
     */
    @Bean
    public RedissonClient redissonClient() {
        boolean isCluster = false;
        RedisProperties.Cluster cluster = properties.getCluster();
        if (Objects.nonNull(cluster) && CollUtil.size(cluster.getNodes()) > 0) {
            isCluster = true;
        }

        Config config = new Config();

        if (isCluster) {
            ClusterServersConfig clusterServersConfig = config.useClusterServers();
            // 设置1秒钟ping一次来维持连接
            clusterServersConfig.setPingConnectionInterval(1000);
            for (var node : cluster.getNodes()) {
                clusterServersConfig.addNodeAddress("redis://" + node);
            }
        } else {
            SingleServerConfig singleServerConfig = config.useSingleServer();
            singleServerConfig.setPingConnectionInterval(1000);
            singleServerConfig.setKeepAlive(true);
            singleServerConfig.setAddress("redis://" + properties.getHost() + ":" + properties.getPort());
            if (CharSequenceUtil.isNotBlank(properties.getPassword())) {
                singleServerConfig.setPassword(properties.getPassword());
            }
            singleServerConfig.setDatabase(properties.getDatabase());
        }


        //使用json序列化方式
        Codec codec = new JsonJacksonCodec();
        config.setCodec(codec);
        try {
            return Redisson.create(config);
        } catch (Exception e) {
            log.error("RedissonClient init error, Exception:", e);
            throw new RedisClientException("RedissonClient init error", e);
        }
    }

}