package com.huake.erp.edm.queue;

import com.huake.erp.edm.entity.EdmEmail;
import com.huake.erp.edm.service.EdmMailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.concurrent.Future;

/**
 * 消费队列
 */
@Slf4j
@Component
public class ConsumeMailQueue {

    @Resource
    EdmMailService mailService;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    /**
     * 控制消费线程在容器关闭时及时退出，避免线程池一直等待阻塞任务。
     */
    private volatile boolean running;
    private Future<?> consumeFuture;

    @PostConstruct
    public void startThread() {
        running = true;
        consumeFuture = threadPoolTaskExecutor.submit(this::pollMail);
    }

    @PreDestroy
    public void stopThread() {
        running = false;
        if (consumeFuture != null) {
            consumeFuture.cancel(true);
        }
        log.info("停止内存邮件消费线程");
    }

    private void pollMail() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                EdmEmail mail = MailQueue.getMailQueue().consume();
                if (mail != null) {
                    log.info("剩余邮件总数:{}", MailQueue.getMailQueue().size());
                    mailService.send(mail);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.info("内存邮件消费线程收到中断，准备退出");
                return;
            } catch (Exception e) {
                if (!running || Thread.currentThread().isInterrupted()) {
                    log.info("内存邮件消费线程已停止");
                    return;
                }
                log.error(e.getMessage(), e);
            }
        }
        log.info("内存邮件消费线程已退出");
    }
}
