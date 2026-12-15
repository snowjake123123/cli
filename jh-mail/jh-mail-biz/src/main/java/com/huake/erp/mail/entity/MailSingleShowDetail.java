package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 群发单显发送明细表
 * <p>
 * 群发单显邮件异步逐收件人发送时，每个收件人发送完成立即落库一条明细，
 * 记录收件人、发送时间、发送状态、重试次数等，供发送结果状态查询。
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString
@TableName("mail_single_show_detail")
@ApiModel(value = "MailSingleShowDetail", description = "群发单显发送明细表")
public class MailSingleShowDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId
    private Long id;

    @ApiModelProperty("群发单显主邮件id(mail_info.mail_id)")
    private Long mailId;

    @ApiModelProperty("群发单显任务id")
    private Long taskId;

    @ApiModelProperty("名单修订号")
    private Integer revisionNo;

    @ApiModelProperty("修订内发送顺序")
    private Integer sequenceNo;

    @ApiModelProperty("发件邮箱账号id")
    private Long accountId;

    @ApiModelProperty("单个收件人邮箱地址")
    private String recipient;

    @ApiModelProperty("规范化收件地址")
    private String normalizedRecipient;

    @ApiModelProperty("该收件人邮件的messageId")
    private String messageId;

    /**
     * @see MailSendStatusEnum
     */
    @ApiModelProperty("发送状态 -1未发送 0成功 1失败 2发送中")
    private Integer sendStatus;

    @ApiModelProperty("任务明细状态")
    private String state;

    @ApiModelProperty("领取token")
    private String claimToken;

    @ApiModelProperty("fencing版本")
    private Long fenceVersion;

    @ApiModelProperty("领取Pod")
    private String leaseOwner;

    @ApiModelProperty("租约截止时间")
    private Date leaseUntil;

    @ApiModelProperty("不得早于此时间发送")
    private Date nextSendAt;

    @ApiModelProperty("选中的随机间隔秒数")
    private Integer selectedIntervalSeconds;

    @ApiModelProperty("进入SMTP时间")
    private Date sendStartedAt;

    @ApiModelProperty("SMTP结果落库时间")
    private Date sendFinishedAt;

    @ApiModelProperty("连续过载延后次数")
    private Integer overloadDeferCount;

    @ApiModelProperty("最近过载延后秒数")
    private Integer overloadDelaySeconds;

    @ApiModelProperty("最近延后原因")
    private String lastDeferReason;

    @ApiModelProperty("最近延后时间")
    private Date lastDeferredAt;

    @ApiModelProperty("发送时间(最终结果时间)")
    private Date sendTime;

    @ApiModelProperty("已重试次数")
    private Integer retryCount;

    @ApiModelProperty("发送失败错误信息")
    private String errorMsg;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("是否删除 0正常 1删除")
    private Integer deleteFlag;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;

}
