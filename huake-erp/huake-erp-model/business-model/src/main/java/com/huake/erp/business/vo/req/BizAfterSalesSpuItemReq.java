package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-06-05
 */

@Getter
@Setter
@ApiModel("售后SPU产品明细")
public class BizAfterSalesSpuItemReq {

    @ApiModelProperty(value = "主键id", required = true)
    private Long id;

    @ApiModelProperty(value = "产品SPU的pdId", required = true)
    @NotNull(message = "{NotNull.BizAfterSales.pdId}")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    @ApiModelProperty(value = "原订单总数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "出运总数")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "来源单据id")
    private Long sourceBillId;

    @ApiModelProperty(value = "来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty(value = "来源单据日期")
    private Date sourceBillDate;

    @ApiModelProperty(value = " 1：新增本单产品， 2：新增")
    private Integer source;

    @ApiModelProperty(value = " 1：新增本单产品， 2：新增")
    private Integer sort;

    @Valid
    @ApiModelProperty(value = "当前SPU对应的SKU售后明细集合", required = true)
    private List<BizAfterSalesSkuItemReq> skuItemList;
}
