package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件归并表
 *
 * @author heyangyang
 * @since 2023-09-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("mail_merger")
@ApiModel(value = "MailMerger对象", description = "邮件归并表")
public class MailMerger implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 邮箱归并id
     */
    @ApiModelProperty(value = "邮箱归并id")
    @TableId(value = "mail_merger_id")
    private Long mailMergerId;

    /**
     * 邮件id
     */
    @ApiModelProperty(value = "邮件id")
    private Long mailId;

    /**
     * 源单类型(BizSourceBillTypeEnum)58 - 客户档案
     */
    @ApiModelProperty(value = "源单类型(BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:往来单位")
    private Integer sourceBillType;

    /**
     * 档案名称
     */
    @ApiModelProperty(value = "档案名称")
    @TableField(exist = false)
    private String sourceBillName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private Long sourceBillId;

    /**
     * 创建者
     */
    @ApiModelProperty(value = "创建者")
    private Long createBy;

    /**
     * 创建者名称
     */
    @ApiModelProperty(value = "创建者名称")
    @TableField(exist = false)
    private String createByName;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
