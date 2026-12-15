package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 订单运输方案卡片
 *
 * @author kimi
 * @since 2024-11-01
 */
@Data
@EqualsAndHashCode
@TableName("biz_order_trans_plan_card")
@ApiModel(value = "BizOrderTransPlanCard", description = "订单运输方案卡片")
public class BizOrderTransPlanCard implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "卡片id")
    @TableId(value = "card_id", type = IdType.ASSIGN_ID)
    private Long cardId;
    /**
     * 单据id
     */
    @ApiModelProperty(value = "单据id")
    private Long billId;
    /**
     * 单据类型
     */
    @ApiModelProperty(value = "单据类型")
    private Integer billType;
    /**
     * 单据编码
     */
    @ApiModelProperty(value = "单据编码")
    private String billCode;
    /**
     * 创建人id
     */
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @TableField(exist = false)
    @Valid
    private List<BizOrderTransPlan> transPlans = new ArrayList<>();

    @TableField(exist = false)
    private Boolean isSaleOrderBatchEdit = false;

    @ApiModelProperty(value = "是否来自销售订单")
    @TableField(value = "is_from_sale_order")
    private Boolean isFromSaleOrder;

    @ApiModelProperty(value = "是否可以由销售订单修改")
    @TableField(value = "is_sale_order_modifiable")
    private Boolean isSaleOrderModifiable;

    @ApiModelProperty(hidden = true)
    @TableField(exist = false)
    private Boolean isCancelOrder;

    @ApiModelProperty(value = "其他单据运输方案是否与销售运输方案不一致，true:不一致，false:一致")
    @TableField(exist = false)
    private Boolean isTransDifferent = false;

}
