package com.huake.erp.product.vo.resp;


import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 销售选产品列表-Sku
 *
 * @author kimi
 * @since 2023-04-06
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductSpuListResp", description = "销售选产品列表-Spu")
public class ProductSkuListResp extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = 648668394635820090L;
    /**
     * 产品分类
     */
    @ApiModelProperty("产品分类")
    private String categoryCnName;

    private String batchNumber;
    private String serialNumber;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty("产品状态")
    private Integer pdType;
    private Integer isEnabled;
    /**
     * 可用库存
     */
    @ApiModelProperty(value = "可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    @ApiModelProperty(value = "供货商类型名称")
    private String supplierTypeName;
}
