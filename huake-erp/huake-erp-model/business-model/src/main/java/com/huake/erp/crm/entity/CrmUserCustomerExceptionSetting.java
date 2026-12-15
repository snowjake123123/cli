package com.huake.erp.crm.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 用户例外设置(CrmUserCustomerExceptionSetting)实体类
 *
 * @author kimi
 * @since 2023-10-27
 */
@Setter
@Getter
@ToString
@TableName(value = "crm_user_customer_exception_setting")
@ApiModel(value = "CrmUserCustomerExceptionSetting", description = "用户例外设置-实体类")
public class CrmUserCustomerExceptionSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 8289584056510786730L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("用户id")
    @NotNull(message = "{NotNull.CrmUserCustomerExceptionSetting.userId}")
    private Long userId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}

