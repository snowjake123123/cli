package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 电子报关单商品明细。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_item")
public class FmsTaxRefundCustomsItem extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("报关单主表ID")
    private Long customsDeclarationId;

    @ApiModelProperty("商品序号")
    private String itemNo;

    @ApiModelProperty("HS商品编码")
    private String hsCode;

    @ApiModelProperty("商品名称")
    private String productName;

    @ApiModelProperty("商品币种")
    private String currency;

    @ApiModelProperty("商品金额")
    private BigDecimal amount;

    @ApiModelProperty("成交数量")
    private BigDecimal declaredQuantity;

    @ApiModelProperty("成交单位")
    private String declaredUnit;

    @ApiModelProperty("第一法定数量")
    private BigDecimal firstQuantity;

    @ApiModelProperty("第一法定单位")
    private String firstUnit;

    @ApiModelProperty("第二法定数量")
    private BigDecimal secondQuantity;

    @ApiModelProperty("第二法定单位")
    private String secondUnit;

    @ApiModelProperty("单位价格")
    private BigDecimal unitPrice;

    @ApiModelProperty("退税率快照")
    private BigDecimal taxRebateRate;

    @Version
    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
