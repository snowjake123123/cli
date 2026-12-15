package com.huake.erp.system.redis;

import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.Codec;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class RedissonLockTest {

    /**
     * 创建定时器
     */
    public static ScheduledThreadPoolExecutor getPoolExecutor() {
        final AtomicInteger cacheTaskNumber = new AtomicInteger(1);
        return new ScheduledThreadPoolExecutor(8, r -> ThreadUtil.newThread(r, StrUtil.format("Pure-Timer-{}", cacheTaskNumber.getAndIncrement())));
    }

    public static RedissonClient getRedissonClient() {
        Config config = new Config();
        SingleServerConfig singleServerConfig = config.useSingleServer();
//            singleServerConfig.setPingConnectionInterval(1000);
//            singleServerConfig.setKeepAlive(true);
        singleServerConfig.setAddress("redis://127.0.0.1:6379");
        singleServerConfig.setPassword("123456");
        singleServerConfig.setDatabase(15);
        //使用json序列化方式
        Codec codec = new JsonJacksonCodec();
        config.setCodec(codec);
        return Redisson.create(config);
    }

    public static void main(String[] args) {
        // 创建Redisson客户端配置
        Config config = new Config();
        config.useSingleServer().setAddress("redis://127.0.0.1:6379").setPassword("123456");

        // 创建Redisson客户端
        RedissonClient redissonClient = getRedissonClient();
        ScheduledThreadPoolExecutor poolExecutor = getPoolExecutor();
        for (int i = 0; i < 8; i++) {
            poolExecutor.submit(() -> {
                try {
                    // 获取锁实例
                    RLock lock = redissonClient.getLock("myLock");
                    if (lock.tryLock(400, 1000, TimeUnit.MILLISECONDS)) {
                        try {
                            // 获取到锁后，执行需要同步的代码
                            log.error("get lock");
                            ThreadUtil.sleep(500);
                        } finally {
                            // 释放锁
                            lock.unlock();
                            log.error("Lock released");
                        }
                    } else {
                        log.error("Unable to acquire lock, performing alternative operations...");
                    }
                } catch (InterruptedException e) {
                    log.error("happen exception", e);
                }
            });
        }
        // 关闭Redisson客户端
//        redissonClient.shutdown();
    }

}

