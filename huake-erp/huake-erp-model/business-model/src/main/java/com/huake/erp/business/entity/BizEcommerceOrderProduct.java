package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 电商订单产品表
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_ecommerce_order_product")
@ApiModel(value = "BizEcommerceOrderProduct对象", description = "电商订单产品表")
public class BizEcommerceOrderProduct extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("产品类型")
    private Integer productType;

    @ApiModelProperty("下架信息快照")
    private Integer offShelfFlagSnapshot;

    @ApiModelProperty("数量")
    private BigDecimal count;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("SKU列表")
    private List<BizEcommerceOrderProductSku> skuList;
}
