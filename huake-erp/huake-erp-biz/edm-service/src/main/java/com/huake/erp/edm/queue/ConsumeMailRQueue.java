package com.huake.erp.edm.queue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.edm.entity.EdmEmail;
import com.huake.erp.edm.redis.Receiver;
import com.huake.erp.edm.redis.RedisListener;
import com.huake.erp.edm.service.EdmMailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.time.LocalDate;
import java.util.Base64;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 消费队列
 */
@Slf4j
@Component
public class ConsumeMailRQueue {

    // 添加每日消费限制
    public static final int DAILY_CONSUMPTION_LIMIT = 1000;
    // 添加每日消费计数器
    public static final String DAILY_CONSUMPTION_LIMIT_REDIS_KEY = "dailyConsumptionLimit";
    private final ObjectMapper objectMapper = new ObjectMapper();
    @Resource
    EdmMailService mailService;
    // 添加上一次检查日期的字段
    private LocalDate lastCheckDate = LocalDate.now();
    @Resource
    private RedisTemplate<String, String> redisTemplate;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 邮件消费线程开关。默认关闭：该线程通过共享连接的 BLPOP/LPOP 高频轮询 Redis，
     * 曾在长期运行后污染共享连接池，拖垮登录鉴权等主业务。需要邮件发件时再打开。
     */
    @Value("${huake.edm.enable-mail-consumer:false}")
    private boolean enableMailConsumer;
    /**
     * 控制消费线程在容器关闭时及时退出，避免 Bean 销毁后继续访问 Redis。
     */
    private volatile boolean running;
    private Future<?> consumeFuture;

    private String serialize(AtomicLong counter) throws JsonProcessingException {
        return objectMapper.writeValueAsString(counter);
    }

    private AtomicLong deserialize(String serializedCounter) throws IOException {
        return objectMapper.readValue(serializedCounter, AtomicLong.class);
    }

    @PostConstruct
    public void startThread() {
        if (!enableMailConsumer) {
            log.info("邮件消费线程未启用（huake.edm.enable-mail-consumer=false），跳过启动");
            return;
        }
        running = true;
        lastCheckDate = LocalDate.now();
        consumeFuture = threadPoolTaskExecutor.submit(this::pollMail);
    }

    @PreDestroy
    public void stopThread() {
        running = false;
        if (consumeFuture != null) {
            consumeFuture.cancel(true);
        }
        log.info("停止 Redis 邮件消费线程");
    }

    private void pollMail() {
        while (running && !Thread.currentThread().isInterrupted()) {
            // 检查日期是否改变，如果改变则重置所有账号的计数器
            if (!lastCheckDate.equals(LocalDate.now())) {
                resetDailyCounts();
                lastCheckDate = LocalDate.now();
            }
            try {
                BoundListOperations<String, String> boundListOps = redisTemplate.boundListOps(RedisListener.REDIS_QUEUE_KEY);
                // 使用非阻塞 leftPop，避免长阻塞命令（BLPOP）长时间占用共享连接池的连接，
                // 从而拖垮主服务其他业务（含登录鉴权 LoginFilter）的 Redis 操作。
                String message = boundListOps.leftPop();
                if (message == null) {
                    // 队列为空时短暂休眠，避免 CPU 空转和反复申请连接
                    Thread.sleep(500);
                    continue;
                }
                byte[] serializedEmail = Base64.getMimeDecoder().decode(message);
                    ByteArrayInputStream bis = new ByteArrayInputStream(serializedEmail);
                    ObjectInputStream ois = new ObjectInputStream(bis);
                    EdmEmail retrievedEmail = (EdmEmail) ois.readObject();
                    // 获取或创建对应的账号计数器
                    String senderAddress = retrievedEmail.getSenderAddress();
                    ValueOperations<String, String> ops = redisTemplate.opsForValue();
                    String counterStr = ops.get(Receiver.DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":" + senderAddress);
                    AtomicLong counter;
                    if (counterStr == null) {
                        counter = new AtomicLong(0);
                        ops.set(Receiver.DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":" + senderAddress, serialize(counter));
                    } else {
                        counter = deserialize(counterStr);
                    }
                    // 检查是否超过每日消费限制
                    if (counter.get() < Receiver.DAILY_CONSUMPTION_LIMIT) {
                        log.info("接收后发送email消息 <{}>", retrievedEmail.getEmail());
                        counter.incrementAndGet();
                        ops.set(Receiver.DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":" + senderAddress, counter.toString());
                        mailService.send(retrievedEmail);
                        Thread.sleep(3000);
                    } else {
                        redisTemplate.opsForList().rightPush(RedisListener.REDIS_QUEUE_KEY, message);
                        // 超过限制后可以考虑让线程短暂休眠，避免CPU空转
                        Thread.sleep(1000);
                    }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.info("Redis 邮件消费线程收到中断，准备退出");
                return;
            } catch (IllegalStateException e) {
                if (!running) {
                    log.info("Redis 邮件消费线程在容器关闭时退出");
                    return;
                }
                log.error(e.getMessage(), e);
            } catch (Exception e) {
                if (!running || Thread.currentThread().isInterrupted()) {
                    log.info("Redis 邮件消费线程已停止");
                    return;
                }
                log.error(e.getMessage(), e);
            }
        }
        log.info("Redis 邮件消费线程已退出");
    }

    private void resetDailyCounts() {
        ValueOperations<String, String> ops = redisTemplate.opsForValue();
        redisTemplate.keys(DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":*").forEach(key -> ops.set(key, "0"));
    }
}
