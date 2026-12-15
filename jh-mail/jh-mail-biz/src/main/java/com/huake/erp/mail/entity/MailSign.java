package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 邮箱签名信息表(MailSign)实体类
 *
 * @author sunxk
 * @since 2023-02-16
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_sign")
@ApiModel(value = "MailSign", description = "邮箱签名信息表")
public class MailSign extends BaseModel {

    @Serial
    private static final long serialVersionUID = 376433951218490300L;

    @TableId
    @ApiModelProperty("邮箱签名id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MailSign.signId}")
    private Long signId;

    @ApiModelProperty("邮箱签名名称")
    @NotBlank(message = "{NotBlank.MailSign.signName}")
    private String signName;

    @ApiModelProperty("签名类型 0-公司 1-个人")
    @NotNull(message = "{NotNull.MailSign.signType}")
    private Integer signType;

    @ApiModelProperty("签名语言类型 0-中文 1-英文 2-中英组合签名")
    @NotNull(message = "{NotNull.MailSign.signLang}")
    private Integer signLang;

    @ApiModelProperty("签名内容")
    @NotBlank(message = "{NotBlank.MailSign.signContent}")
    private String signContent;

    @ApiModelProperty("邮箱账号id 仅签名类型为个人时需要")
    private Long accountId;

    @ApiModelProperty("签名是否启用 0-启用 1-停用")
    private Integer signStatus;

    @ApiModelProperty("使用部门")
    private String deptIds;

    @ApiModelProperty("使用角色")
    private String roleIds;

    @ApiModelProperty("品牌id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long brandId;

    @ApiModelProperty("是否默认邮箱签名 0是 1否")
    private Integer isDefault;

    @ApiModelProperty("所属组织id")
    private Long orgId;

}

