package com.huake.erp.job.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 任务创建参数
 *
 * @author lwk
 * @date 2024/10/09
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class XxlJobReq {
    /**
     * 任务描述
     */
    private String jobDesc;
    /**
     * 负责人
     */
    private String author;
    /**
     * 执行器，任务参数
     */
    private String executorParam;
    /**
     * 触发计划时间
     */
    private LocalDateTime triggerTime;
}
