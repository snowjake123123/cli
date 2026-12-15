package com.huake.erp.mail.vo.send;

import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDate;


/**
 * 邮件发送结果
 *
 * @author xiaokang
 * @since 2023-09-15
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("邮件发送结果")
public class MailSendResult implements Serializable {

    @Serial
    private static final long serialVersionUID = -6591826746627846028L;

    @ApiModelProperty("邮件MESSAGE_ID")
    private String messageId;

    /**
     * @see MailSendStatusEnum
     */
    @ApiModelProperty("发送状态 -1未发送, 0-成功 1-失败 2-发送中")
    private Integer sendStatus;

    @ApiModelProperty(value = "发送邮件信息")
    private MailInfo sendInfo;

    @ApiModelProperty(value = "发送失败错误信息")
    private String errorMsg;

    @ApiModelProperty(value = "所有发送邮件的Message-ID列表（并行发送时使用）")
    private List<String> allMessageIds;

    @ApiModelProperty("群发单显任务id")
    private Long taskId;

    @ApiModelProperty("额度归属日期")
    private LocalDate quotaDate;

    @ApiModelProperty("本次受理或锁定地址数")
    private Integer acceptedCount;

    @ApiModelProperty("受理后剩余额度")
    private Integer remainingCount;

    @ApiModelProperty("群发单显任务状态")
    private String taskState;

    @ApiModelProperty("群发单显任务版本")
    private Long taskVersion;

    public MailSendResult(String messageId, Integer sendStatus) {
        this.messageId = messageId;
        this.sendStatus = sendStatus;
    }

    public MailSendResult(String messageId, Integer sendStatus, String errorMsg) {
        this.messageId = messageId;
        this.sendStatus = sendStatus;
        this.errorMsg = errorMsg;
    }
}
