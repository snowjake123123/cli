package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件读信状态表
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@Data
@TableName("mail_read_status")
@ApiModel(value = "MailReadStatus", description = "邮件读信状态表")
public class MailReadStatus implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId
    private Long id;

    @ApiModelProperty("发件id")
    private Long mailId;

    @ApiModelProperty("邮箱账号")
    private String accountNo;

    @ApiModelProperty("读信状态：1-未读，2-部分已读，3-全部已读")
    private Integer status;

    @ApiModelProperty("读信时间")
    private Date readTime;
}
