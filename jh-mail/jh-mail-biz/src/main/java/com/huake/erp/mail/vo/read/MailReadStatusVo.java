package com.huake.erp.mail.vo.read;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件读信状态详情VO
 *
 * @author 杨海生
 * @since 2026-01-30
 */
@Data
@ApiModel(value = "MailReadStatusVo", description = "邮件读信状态详情VO")
public class MailReadStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("发件id")
    private Long mailId;

    @ApiModelProperty("收件人邮箱账号")
    private String accountNo;

    @ApiModelProperty("读信状态：对方未读、对方已读")
    private String status;

    @ApiModelProperty("读信时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date readTime;
}
