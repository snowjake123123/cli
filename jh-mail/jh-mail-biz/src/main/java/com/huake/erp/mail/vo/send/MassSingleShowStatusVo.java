package com.huake.erp.mail.vo.send;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 群发单显发送状态查询结果
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MassSingleShowStatusVo", description = "群发单显发送状态查询结果")
public class MassSingleShowStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主邮件id")
    private Long mailId;

    /**
     * @see MailSendStatusEnum
     */
    @ApiModelProperty("主邮件发送状态 -1未发送 0成功 1失败 2发送中")
    private Integer sendStatus;

    @ApiModelProperty("发送时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date sendDate;

    @ApiModelProperty("收件人总数")
    private Integer totalCount;

    @ApiModelProperty("发送成功数")
    private Integer successCount;

    @ApiModelProperty("发送失败数")
    private Integer failedCount;

    @ApiModelProperty("发送中数")
    private Integer sendingCount;

    @ApiModelProperty("结果未知数")
    private Integer unknownCount;

    @ApiModelProperty("任务状态")
    private String taskState;

    @ApiModelProperty("任务id")
    private Long taskId;

    @ApiModelProperty("任务版本")
    private Long taskVersion;

    @ApiModelProperty("各收件人发送明细(含收件人、发送时间、发送状态、重试次数)")
    private List<MailSingleShowDetail> details;

}
