package com.huake.erp.mail.controller;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.pool.MailPoolStats;
import com.huake.erp.mail.pool.MailStoreWrapper;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("mail/pool")
public class MailPoolController {

    // 用于调试/演示：跨请求持有借出的连接。并发环境下需使用线程安全结构。
    private static final ConcurrentHashMap<Long, MailStoreWrapper> MAIL_STORE_WRAPPER_MAP = new ConcurrentHashMap<>();
    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;

    @GetMapping("borrowConnection/{accountId}/{key}")
    public BaseResult<String> borrowConnection(@PathVariable("accountId") long accountId, @PathVariable("key") long key) {
        MailStoreWrapper mailStoreWrapper;
        try {
            mailStoreWrapper = mailConnectionPoolManager.borrowConnection(accountId);
            // 防止并发下的重复key：如已存在则归还刚借出的连接并提示失败
            MailStoreWrapper prev = MAIL_STORE_WRAPPER_MAP.putIfAbsent(key, mailStoreWrapper);
            if (prev != null) {
                // 将刚借出的连接归还，避免资源泄漏
                mailConnectionPoolManager.returnConnection(mailStoreWrapper, accountId);
                log.warn("key：{}已存在，请更换key", key);
                return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
            }
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
        return BaseResult.ofSuccess(mailStoreWrapper.getConnectionId());
    }

    @GetMapping("returnConnection/{accountId}/{key}")
    public BaseResult<String> returnConnection(@PathVariable("accountId") long accountId, @PathVariable("key") long key) {

        if (!MAIL_STORE_WRAPPER_MAP.containsKey(key)) {
            log.error("要释放的连接key:{}不存在", key);
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }

        MailStoreWrapper wrapper = MAIL_STORE_WRAPPER_MAP.remove(key);
        if (wrapper == null) {
            log.error("要释放的连接key:{}不存在或已被释放", key);
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
        // 使用连接自身的accountKey进行归还，避免错误的accountId导致归还失败或误销毁
        mailConnectionPoolManager.returnConnection(wrapper, wrapper.getAccountId());
        return BaseResult.ofSuccess();
    }

    @GetMapping("getAllKey")
    public BaseResult<String> getAllKey() {
        return BaseResult.ofSuccess(JSON.toJSONString(MAIL_STORE_WRAPPER_MAP.keySet()));
    }

    @GetMapping("monitor")
    public BaseResult<Object> getPoolMonitor(@RequestParam(value = "accountId", required = false, defaultValue = "0") long accountId) {
        Map<Long, MailPoolStats> statsMap;
        if (accountId == 0) {
            statsMap = mailConnectionPoolManager.getStats();
            return BaseResult.ofSuccess(statsMap);
        }
        statsMap = mailConnectionPoolManager.getStats();
        MailPoolStats mailPoolStats = statsMap.get(accountId);
        return BaseResult.ofSuccess(mailPoolStats);
    }
}
