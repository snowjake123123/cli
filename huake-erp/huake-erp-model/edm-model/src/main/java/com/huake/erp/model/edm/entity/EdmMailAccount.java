package com.huake.erp.model.edm.entity;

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

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * EDM邮箱账号信息表
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "edm_mail_account")
@ApiModel(value = "EdmMailAccount邮箱账号", description = "EDM邮箱账号信息表")
public class EdmMailAccount extends BaseModel {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("邮箱账号id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmMailAccount.accountId}")
    private Long accountId;

    @ApiModelProperty("邮箱昵称")
    private String accountNickname;

    @ApiModelProperty("邮箱账号")
    @NotBlank(message = "{NotBlank.EdmMailAccount.accountNo}")
    @Email(message = "{Email.EdmMailAccount.accountNo}")
    private String accountNo;

    @ApiModelProperty("密码|授权码")
    @NotBlank(message = "{NotBlank.EdmMailAccount.accountPass}")
    private String accountPass;

    @ApiModelProperty("账号类型 1-用户 2-部门")
    private Integer accountType;

    @ApiModelProperty("是否默认")
    private Boolean isDefault;


    @ApiModelProperty("邮箱品牌id")
    private Long brandId;

    @ApiModelProperty("回复地址")
    private String replyAddress;

    @ApiModelProperty("所属组织id")
    private Long orgId;

}
