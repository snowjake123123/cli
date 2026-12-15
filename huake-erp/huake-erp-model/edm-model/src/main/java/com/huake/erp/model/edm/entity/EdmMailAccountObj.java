package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * EDM邮箱账号用户信息表
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@TableName(value = "edm_mail_account_obj")
@ApiModel(value = "EdmMailAccountObj邮箱账号", description = "EDM邮箱账号用户信息表")
public class EdmMailAccountObj implements Serializable {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮箱账号id")
    private Integer objType;

    @ApiModelProperty("用户id")
    private Long objId;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
