package com.huake.erp.mail.vo;

import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 邮件同步消息体 dto
 *
 * @author xiaokang
 * @since 2025-08-12
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MailSyncBodyVo {

    private SecurityUserInfo securityUserInfo;

    private MailAccountVo accountVo;

    private List<MailFolderInfo> folderInfos;

    // 优化相关字段

    /**
     * 任务ID（用于优化版同步）
     */
    private Long taskId;

    /**
     * 时间窗口开始时间
     */
    private LocalDateTime windowStart;

    /**
     * 时间窗口结束时间
     */
    private LocalDateTime windowEnd;

    /**
     * 同步策略
     */
    private String syncStrategy;

    /**
     * 任务优先级（1-10，数字越小优先级越高）
     */
    private Integer priority;

    /**
     * 是否启用优化模式
     */
    private Boolean optimizedMode;

    /**
     * 批量大小
     */
    private Integer batchSize;

    /**
     * 最大并发数
     */
    private Integer maxConcurrency;

}
