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
 * 订单作废任务关联表(BizOrderCancelTask)实体类
 *
 * @author xiaokang
 * @since 2024-11-11 13:34:08
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_order_cancel_task_rel")
@ApiModel(value = "BizOrderCancelTaskRel", description = "订单作废任务关联表-实体类")
public class BizOrderCancelTaskRel implements Serializable {

    @Serial
    private static final long serialVersionUID = -30320174631145275L;


    @ApiModelProperty("主键ID")
    @TableId
    private Long relId;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    private Long taskId;
    /**
     * 订单ID
     */
    @ApiModelProperty("订单ID")
    private Long orderId;
    /**
     * 订单类型
     */
    @ApiModelProperty("订单类型")
    private Integer orderType;
    /**
     * 订单编号
     */
    @ApiModelProperty("订单编号")
    private String orderCode;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

}


