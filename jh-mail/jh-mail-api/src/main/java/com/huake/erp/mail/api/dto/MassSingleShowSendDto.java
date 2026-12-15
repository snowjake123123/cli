package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 群发单显异步发送消息体
 * <p>
 * 主流程在事务内投递该消息到 RocketMQ，消费者收到后加载主邮件与正文、附件，
 * 逐收件人发送并立即落库明细、更新主记录发送状态。
 * 仅携带必要标识，正文与附件由消费者从库中加载，避免大对象经 MQ 传输。
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "MassSingleShowSendDto", description = "群发单显异步发送消息体")
public class MassSingleShowSendDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("群发单显主邮件id(mail_info.mail_id)")
    private Long mailId;

    @ApiModelProperty("发件邮箱账号id")
    private Long accountId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("发件人用户id(用于构建安全上下文)")
    private Long userId;

}
