package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 发件箱邮件已读追踪(MailSendTrace)实体类
 *
 * @author xiaokang
 * @since 2024-04-08 08:52:04
 */
@Setter
@Getter
@ToString
@TableName(value = "mail_send_trace")
@ApiModel(value = "MailSendTrace", description = "发件箱邮件已读追踪-实体类")
public class MailSendTrace implements Serializable {

    @Serial
    private static final long serialVersionUID = 543450229964129383L;
    /**
     * 追踪邮件id
     */
    @ApiModelProperty("追踪邮件id")
    @TableId
    private Long traceMailId;
    /**
     * 最后阅读时间
     */
    @ApiModelProperty("最后阅读时间")
    private Date lastReadTime;
    /**
     * 最后阅读ip地址
     */
    @ApiModelProperty("最后阅读ip地址")
    private String lastIpAddress;
    /**
     * 最后阅读ip所在地
     */
    @ApiModelProperty("最后阅读ip所在地")
    private String lastIpLocation;
    /**
     * 阅读总次数
     */
    @ApiModelProperty("阅读总次数")
    private Integer readCount;

}