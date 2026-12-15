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
 * 电商出库单产品表
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_ecommerce_outbound_product")
@ApiModel(value = "BizEcommerceOutboundProduct对象", description = "电商出库单产品表")
public class BizEcommerceOutboundProduct extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("出库单id")
    private Long outboundId;

    @ApiModelProperty("订单数量")
    private BigDecimal orderQuantity;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("SKU列表")
    private List<BizEcommerceOutboundProductSku> skuList;
}
