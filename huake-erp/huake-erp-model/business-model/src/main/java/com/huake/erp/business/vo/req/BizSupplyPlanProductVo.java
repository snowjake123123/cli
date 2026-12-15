package com.huake.erp.business.vo.req;

import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 供货计划单产品信息集合实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货计划单产品信息集合实体类")
public class BizSupplyPlanProductVo extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -1516158275567305158L;

    @ApiModelProperty("采购类型；0：出口 1：内销 2：新增 -1：合并 PurchaseTypeEnum")
    private Integer purchaseType;

    @ApiModelProperty("单据来源类型")
    private Integer sourceType;

    @ApiModelProperty("原单据id")
    private Long sourceOrderId;

    @ApiModelProperty("原单据编号")
    private String sourceOrderCode;

    @ApiModelProperty("原制单人id")
    private String sourceOrderCreateBy;

    @ApiModelProperty("原制单人")
    private String sourceOrderBy;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty("产品图片地址")
    private String pdMainPath;

    @ApiModelProperty("销售数量")
    private BigDecimal saleNum;

    @ApiModelProperty("产品SKU数量")
    private BigDecimal skuPdCount;

    @ApiModelProperty("销售单价")
    private BigDecimal salePrice;

    @ApiModelProperty("币别Id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("交货日期")
    private Date deliveryDate;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("供货计划单")
    private Long supplyPlanId;

    @ApiModelProperty("销售单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售单制单人id")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售单制单人")
    private String saleOrderBy;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty(name = "源单产品包装快照id")
    private Long packageSnapshotId;

}
