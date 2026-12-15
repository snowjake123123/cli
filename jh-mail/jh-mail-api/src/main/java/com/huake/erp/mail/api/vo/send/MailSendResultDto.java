package com.huake.erp.mail.api.vo.send;

import com.huake.erp.mail.api.dto.MailInfoDto;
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
public class MailSendResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -6591826746627846028L;

    @ApiModelProperty("邮件MESSAGE_ID")
    private String messageId;
    @ApiModelProperty("发送状态 -1未发送, 0-成功 1-失败 2-发送中")
    private Integer sendStatus;

    @ApiModelProperty(value = "发送邮件信息")
    private MailInfoDto sendInfo;

    @ApiModelProperty(value = "发送失败错误信息")
    private String errorMsg;

    @ApiModelProperty(value = "所有发送邮件的Message-ID列表（并行发送时使用）")
    private List<String> allMessageIds;

    public MailSendResultDto(String messageId, Integer sendStatus) {
        this.messageId = messageId;
        this.sendStatus = sendStatus;
    }

    public MailSendResultDto(String messageId, Integer sendStatus, String errorMsg) {
        this.messageId = messageId;
        this.sendStatus = sendStatus;
        this.errorMsg = errorMsg;
    }
}
