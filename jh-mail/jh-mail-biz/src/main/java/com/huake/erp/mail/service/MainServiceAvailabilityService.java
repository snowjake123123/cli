package com.huake.erp.mail.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.feign.RemoteMainServiceAvailabilityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 主服务可用性检查服务
 *
 * @author 杨海生
 * @since 2026-07-13
 */
@Slf4j
@Service
public class MainServiceAvailabilityService {

    @Resource
    private RemoteMainServiceAvailabilityService remoteMainServiceAvailabilityService;

    /**
     * 检查主服务是否可接收邮件相关请求
     *
     * @return 主服务是否可用
     */
    public boolean isAvailable() {
        try {
            BaseResult<Boolean> result = remoteMainServiceAvailabilityService.isMailAvailable();
            if (result == null || !result.isSuccess() || !Boolean.TRUE.equals(result.getData())) {
                log.warn("主服务可用性检查未通过，result={}", result);
                return false;
            }
            return true;
        } catch (Exception e) {
            // 连接失败、超时等异常统一按不可用处理，由入口决定重试或稍后处理。
            log.warn("主服务可用性检查失败，按不可用处理，errorType={}, error={}",
                    e.getClass().getSimpleName(), e.getMessage());
            return false;
        }
    }
}
