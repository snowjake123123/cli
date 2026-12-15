package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存-关联订单(WmsInvRelationOrder)表实体类
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
@TableName(value = "wms_inv_relation_order")
@ApiModel(value = "WmsInvRelationOrder", description = "库存-关联订单")
public class WmsInvRelationOrder implements Serializable {
    @Serial
    private static final long serialVersionUID = 180038861184553326L;

    @TableId(value = "relation_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long relationId;

    @ApiModelProperty(value = "订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "订单id")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单制单人ID")
    private Long orderCreateBy;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}

