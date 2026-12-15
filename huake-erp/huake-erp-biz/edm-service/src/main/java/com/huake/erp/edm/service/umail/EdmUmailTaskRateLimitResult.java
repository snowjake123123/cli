package com.huake.erp.edm.service.umail;

import lombok.Getter;
import lombok.Setter;

/**
 * UMail建任务限流结果
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Getter
@Setter
public class EdmUmailTaskRateLimitResult {

    /**
     * 是否已成功占用额度
     */
    private boolean acquired;

    /**
     * 是否因为额度耗尽被拒绝
     */
    private boolean rateLimitExhausted;

    /**
     * 已占用额度的票据
     */
    private String permitToken;

    /**
     * 窗口中最早释放额度的时间戳
     */
    private Long earliestReleaseTime;

    /**
     * 当前窗口内已占用额度数量
     */
    private Long currentWindowCount;
}
