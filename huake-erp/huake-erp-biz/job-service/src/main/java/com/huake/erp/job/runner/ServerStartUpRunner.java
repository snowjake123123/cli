package com.huake.erp.job.runner;

import com.huake.erp.common.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * @author xiaokang
 * @since 2024-01-30
 */
@Slf4j
@Component
public class ServerStartUpRunner implements CommandLineRunner {


    @Override
    public void run(String... args) {
        RedisUtil.delByPattern("menu", RedisUtil.LikeType.ALL);
        RedisUtil.delByPattern("role", RedisUtil.LikeType.ALL);
    }
}
