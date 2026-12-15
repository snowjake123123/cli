package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 采购订单相关产品信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-22
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单相关产品信息")
public class BizPurchaseOrderProductRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1663474650461213359L;
    
    @ApiModelProperty("id")
    private Long id;
    
    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;

    @ApiModelProperty("来源单据编码")
    private String sourceOrderCode;

    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;

    @ApiModelProperty("采购类型")
    private String purchaseType;

    @ApiModelProperty("产品编号")
    private String pdCode;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;

    @ApiModelProperty("产品规格")
    private String specsCnName;

    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @ApiModelProperty("产品数量")
    private BigDecimal pdNum;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayNum;

    @ApiModelProperty("销售数量")
    private BigDecimal saleNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "本位币金额")
    @TableField(value = "base_currency_product_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyProductAmount;

    @ApiModelProperty(value = "本位币单价")
    @TableField(value = "base_currency_unit_price", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyUnitPrice;

    @ApiModelProperty("厂家货号")
    private String manufacturerNo;

    @ApiModelProperty("交货周期(天)")
    private Integer deliveryCycle;
    
    @ApiModelProperty(value = "产品包装主键id")
    private Long pdPackageId;
    
    @ApiModelProperty(value = "包装件数")
    private BigDecimal packageNum;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;
    
    @ApiModelProperty(name = "产品包装快照id")
    private Long packageSnapshotId;
    
    @ApiModelProperty("实际入库")
    private BigDecimal actualInStorage;
    private BigDecimal totalNum;
    private Boolean isSnapshotOrder = false;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
