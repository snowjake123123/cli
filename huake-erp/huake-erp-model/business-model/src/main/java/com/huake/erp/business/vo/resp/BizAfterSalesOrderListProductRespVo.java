package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @author jiangzc
 * @since 2026-06-22
 */
@Data
@ApiModel(value = "BizAfterSalesOrderListProductRespVo", description = "售后单据商品明细列表返回对象")
public class BizAfterSalesOrderListProductRespVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "售后单据ID")
    private Long billId;

    @ApiModelProperty(value = "来源单据ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty(value = "来源单据日期")
    private LocalDate sourceBillDate;

    @ApiModelProperty(value = "SPU商品ID")
    private Long pdId;

    @ApiModelProperty(value = "SPU商品缩略图")
    private String pdMainPath;

    @ApiModelProperty(value = "SPU商品编码")
    private String pdCode;

    @ApiModelProperty(value = "SKU商品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU商品编码")
    private String skuPdCode;

    @ApiModelProperty(value = "商品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "商品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "规格中文名称")
    private String specsCnName;

    @ApiModelProperty(value = "下单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "已发货数量")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "出库发货数量")
    private BigDecimal outSendNum;

    @ApiModelProperty(value = "效期截止日期")
    private Integer sellByDate;

    @ApiModelProperty(value = "保修截止日期")
    private LocalDate warrantyDeadline;

    @ApiModelProperty(value = "售后类型ID")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后类型名称")
    private String afterSalesType;

    @ApiModelProperty(value = "售后原因ID")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因名称")
    private String afterSalesReason;

    @ApiModelProperty(value = "补发数量")
    private BigDecimal reissueQuantity;

    @ApiModelProperty(value = "退回数量")
    private BigDecimal returnQuantity;
}
