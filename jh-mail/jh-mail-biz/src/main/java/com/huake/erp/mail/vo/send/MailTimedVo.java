package com.huake.erp.mail.vo.send;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 定时邮件vo
 *
 * @author xiaokang
 * @since 2023-10-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailTimedVo", description = "MailAddRemarkVo")
public class MailTimedVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1318179379548443481L;

    @ApiModelProperty("邮件id")
    @NotNull(message = "{NotNull.MailTimedVo.mailId}")
    private Long mailId;

    @ApiModelProperty("时区code")
    private String utcZoneCode;

    @ApiModelProperty("所在时区发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date zoneSendTime;

    @NotNull(message = "{NotNull.MailTimedVo.expectSendTime}")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty("预期发送时间")
    private Date expectSendTime;

}
