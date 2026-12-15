package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存预警规则-产品关联表
 *
 * @author system
 * @since 2023-04-03
 */
@Getter
@Setter
@TableName(value = "wms_inv_warning_rule_product_rel")
@ApiModel(value = "WmsInvWarningRuleProductRel对象", description = "库存预警规则-产品关联表")
public class WmsInvWarningRuleProductRel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 预警规则ID
     */
    @ApiModelProperty(value = "预警规则ID")
    private Long ruleId;

    /**
     * 产品ID
     */
    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
