package com.huake.erp.edm.service.umail;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * UMail任务预构建对象
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Getter
@Setter
@ToString
public class EdmUmailPreparedTask {

    /**
     * 活动ID
     */
    private Long campaignId;

    /**
     * 模板ID
     */
    private Long templateId;

    /**
     * 客群ID
     */
    private Long groupId;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * UMail联系人分类ID
     */
    private Long umailListId;

    /**
     * UMail模板ID
     */
    private Long umailTplId;

    /**
     * 批次号
     */
    private Integer batchNo;

    /**
     * 本地计划发送人数
     */
    private Integer planCount;

    /**
     * UMail过滤后的真实待发人数
     */
    private Long realRecipientCount;

    /**
     * 模板真实大小(KB)
     */
    private Long templateSizeKb;

    /**
     * 单封营销点数
     */
    private Integer pointsPerMail;

    /**
     * 任务冻结营销点数
     */
    private Long reservedCost;

    /**
     * 预构建冻结日志主键，仅运行期用于回填稳定 task 备注
     */
    private Long freezeLogId;

    /**
     * 发件人昵称
     */
    private String senderName;

    /**
     * 回复地址
     */
    private String replyAddress;
}
