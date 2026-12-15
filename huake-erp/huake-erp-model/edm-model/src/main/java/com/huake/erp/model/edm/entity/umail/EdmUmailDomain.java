package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件营销-域名 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName("edm_umail_domain")
@ApiModel(value = "EdmUmailDomain", description = "邮件营销-域名")
public class EdmUmailDomain implements Serializable {

    @Serial
    private static final long serialVersionUID = -9217556657831488755L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "ID")
    private Long id;

    @ApiModelProperty("域名")
    private String domain;

    @ApiModelProperty("DKIM值（UMail返回）")
    private String dkim;

    @ApiModelProperty("状态：1待验证 2验证通过 3验证失败")
    private Integer status;

    @ApiModelProperty("验证时间")
    private Date verifyTime;

    @ApiModelProperty("账号数量")
    private Integer accountCount;

    @ApiModelProperty("域名类型：1系统域名 2自定义域名")
    private Integer domainType;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;
}
