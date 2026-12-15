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
 * 收件箱邮件（非分管人）已读记录表(MailReceiveSeenRecord)实体类
 *
 * @author makejava
 * @since 2024-04-01 13:22:08
 */
@Setter
@Getter
@ToString
@TableName(value = "mail_receive_seen_record")
@ApiModel(value = "MailReceiveSeenRecord", description = "收件箱邮件已读记录表-实体类")
public class MailReceiveSeenRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = -22248541705054360L;
    /**
     * 已读记录ID
     */
    @ApiModelProperty("已读记录ID")
    @TableId
    private Long recordId;
    /**
     * 邮件ID
     */
    @ApiModelProperty("邮件ID")
    private Long mailId;
    /**
     * 分管人ID
     */
    @ApiModelProperty("分管人ID")
    private Long userId;
    /**
     * 是否已读
     */
    @ApiModelProperty("是否已读")
    private Boolean isSeen;
    /**
     * 已读时间
     */
    @ApiModelProperty("已读时间")
    private Date seenTime;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}

