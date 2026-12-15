package com.huake.erp.business.entity.cancel;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单作废发起记录源单关联表(BizOrderCancelFlowRel)实体类
 *
 * @author xiaokang
 * @since 2024-11-11 13:28:15
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_order_cancel_flow_rel")
@ApiModel(value = "BizOrderCancelFlowRel", description = "订单作废发起记录源单关联表-实体类")
public class BizOrderCancelFlowRel implements Serializable {

    @Serial
    private static final long serialVersionUID = 911835722752366635L;

    @ApiModelProperty("主键ID")
    @TableId
    private Long relId;
    /**
     * 流程ID
     */
    @ApiModelProperty("流程ID")
    private Long flowId;
    /**
     * 是否主订单
     */
    @ApiModelProperty("是否主订单")
    private Boolean isMasterOrder;
    /**
     * 源订单ID
     */
    @ApiModelProperty("源订单ID")
    private Long sourceOrderId;
    /**
     * 源订单类型
     */
    @ApiModelProperty("源订单类型")
    private Integer sourceOrderType;
    /**
     * 源订单编号
     */
    @ApiModelProperty("源订单编号")
    private String sourceOrderCode;
    /**
     * 源订单原状态
     */
    @ApiModelProperty("源订单原状态")
    private Integer sourceOrderStatus;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}


