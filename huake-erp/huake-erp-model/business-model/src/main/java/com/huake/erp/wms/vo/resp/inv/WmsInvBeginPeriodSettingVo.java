package com.huake.erp.wms.vo.resp.inv;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 入库单价重置入参
 *
 * @author kimi
 * @since 2024-05-13
 **/
@Setter
@Getter
@ToString
public class WmsInvBeginPeriodSettingVo {
    @ApiModelProperty(value = "产品SKUID")
    @NotNull(message = "{NotNull.WmsInvBeginPeriodSettingVo.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty(value = "仓库ID")
    @NotEmpty(message = "{NotEmpty.WmsInvBeginPeriodSettingVo.whsIdList}")
    private List<Long> whsIdList;

    @ApiModelProperty(value = "单价")
    @NotNull(message = "{NotNull.WmsInvBeginPeriodSettingVo.unitPrice}")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "成本")
    private BigDecimal cost;

    @ApiModelProperty(value = "现存库存")
    private BigDecimal invCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "变更记录")
    private List<WmsInvPriceResetRecordRespVo> recordList;
}
