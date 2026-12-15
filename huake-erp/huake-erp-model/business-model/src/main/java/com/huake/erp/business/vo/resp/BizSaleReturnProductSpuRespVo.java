package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 销售退货单-SPU产品行响应VO
 *
 * @author lwk
 * @since 2026-06-10
 */
@Data
@ApiModel(value = "BizSaleReturnProductSpuRespVo", description = "销售退货单-SPU产品行响应VO")
public class BizSaleReturnProductSpuRespVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "销售退货单ID")
    private Long billId;

    @ApiModelProperty(value = "源单ID（销售订单ID/售后服务单ID）")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 12-内销 13-外销 40-售后服务单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceBillDate;

    @ApiModelProperty(value = "SPU快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "规格中文名称")
    private String specsCnName;

    @ApiModelProperty(value = "规格英文名称")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "品牌ID")
    private Long brandId;

    @ApiModelProperty(value = "品牌中文名称")
    private String brandNameCn;

    @ApiModelProperty(value = "品牌英文名称")
    private String brandNameEn;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "实发总数（SPU下所有SKU实发数量汇总）")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "发货单ID")
    private Long invoiceId;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "产品主图缩略图")
    private String pdMainPath;

    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnsCount;

    @ApiModelProperty(value = "SKU明细列表")
    private List<BizSaleReturnProductSkuRespVo> skuItemList;
}
