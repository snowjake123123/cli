package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 邮件与客户关系中间表
 *
 * @author lwk
 * @date 2025/08/07
 */
@Setter
@Getter
@ToString
@TableName(value = "crm_mail_relation")
@ApiModel(value = "CrmMailRelation", description = "邮件与客户关系中间表")
public class CrmMailRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 414793580249965522L;

    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("邮件id")
    private Long mailId;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("邮件类型（1发件、2收件）")
    private Integer type;

    @ApiModelProperty("邮件地址")
    private String mail;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
