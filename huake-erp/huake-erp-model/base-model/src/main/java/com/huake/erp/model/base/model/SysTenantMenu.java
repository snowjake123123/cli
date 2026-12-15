package com.huake.erp.model.base.model;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 租户独立授权菜单表
 *
 * @author xiaokang
 * @since 2025-07-24
 */
@Getter
@Setter
@ToString
@TableName(value = "sys_tenant_menu")
@ApiModel(value = "SysTenantMenu", description = "租户独立授权菜单表")
public class SysTenantMenu implements Serializable {

    @Serial
    private static final long serialVersionUID = -45810409186823487L;

    private Long tenantId;

    private Long menuId;

    private Long createBy;

    private Date createTime;
}

