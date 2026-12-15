package com.huake.erp.edm.redis;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.edm.entity.EdmEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.time.LocalDate;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;

public class Receiver {
    // 添加每日消费限制
    public static final int DAILY_CONSUMPTION_LIMIT = 1000;
    // 添加每日消费计数器
    public static final String DAILY_CONSUMPTION_LIMIT_REDIS_KEY = "dailyConsumptionLimit";
    private static final Logger LOGGER = LoggerFactory.getLogger(Receiver.class);
    private final CountDownLatch latch;
    private final ObjectMapper objectMapper = new ObjectMapper();
    // 添加上一次检查日期的字段
    private LocalDate lastCheckDate = LocalDate.now();
    @Resource
    private RedisTemplate<String, String> redisTemplate;


    public Receiver(CountDownLatch latch) {
        this.latch = latch;
    }

    private String serialize(AtomicLong counter) throws JsonProcessingException {
        return objectMapper.writeValueAsString(counter);
    }

    private AtomicLong deserialize(String serializedCounter) throws IOException {
        return objectMapper.readValue(serializedCounter, AtomicLong.class);
    }

    private void resetDailyCounts() {
        ValueOperations<String, String> ops = redisTemplate.opsForValue();
        redisTemplate.keys(DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":*").forEach(key -> ops.set(key, "0"));
    }

    public void receiveMessage(String message) {
        // 检查日期是否改变，如果改变则重置所有账号的计数器
        if (!lastCheckDate.equals(LocalDate.now())) {
            resetDailyCounts();
            lastCheckDate = LocalDate.now();
        }
        LOGGER.info("接收广播消息 <{}>", message);
        if (message == null) {
            LOGGER.info("接收广播消息 <" + null + ">");
        } else {
            byte[] serializedEmail = Base64.getMimeDecoder().decode(message);
            try {
                ByteArrayInputStream bis = new ByteArrayInputStream(serializedEmail);
                ObjectInputStream ois = new ObjectInputStream(bis);
                EdmEmail retrievedEmail = (EdmEmail) ois.readObject();
                String senderAddress = retrievedEmail.getSenderAddress();
                ValueOperations<String, String> ops = redisTemplate.opsForValue();
                String counterStr = ops.get(DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":" + senderAddress);
                AtomicLong counter;
                if (counterStr == null) {
                    counter = new AtomicLong(0);
                    ops.set(DAILY_CONSUMPTION_LIMIT_REDIS_KEY + ":" + senderAddress, serialize(counter));
                } else {
                    counter = deserialize(counterStr);
                }
                // 检查是否超过每日消费限制
                if (counter.get() < DAILY_CONSUMPTION_LIMIT) {
                    LOGGER.info("接收email消息内容 <{}>", retrievedEmail.getContent());
                    redisTemplate.opsForList().rightPush(RedisListener.REDIS_QUEUE_KEY, message);
                } else {
                    LOGGER.warn("账号 {} 已达到每日消费限制，不再处理更多消息。", senderAddress);
                    redisTemplate.opsForList().rightPush(RedisListener.REDIS_QUEUE_KEY, message);
                }
            } catch (JsonParseException e) {
                e.printStackTrace();
            } catch (JsonMappingException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        latch.countDown();
    }
}
