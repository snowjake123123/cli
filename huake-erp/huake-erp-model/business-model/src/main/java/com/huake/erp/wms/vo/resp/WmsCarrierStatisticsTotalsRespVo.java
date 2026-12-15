package com.huake.erp.wms.vo.resp;

import java.math.BigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 承运商报表全量合计及组织币别。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel(value = "WmsCarrierStatisticsTotalsRespVo", description = "承运商分析报表顶部统计及当前筛选结果跨页合计")
public class WmsCarrierStatisticsTotalsRespVo {

    /**
     * 当前筛选范围的承运商数量。
     */
    @ApiModelProperty(value = "承运商数量", notes = "当前全部筛选结果中，有 ID 按 ID、无 ID 按去除首尾空格后的名称分别去重计数，空名称计为一组")
    private Long carrierCount;

    /**
     * 当前筛选范围的结算单数量，单位次。
     */
    @ApiModelProperty(value = "承运次数", notes = "合计接口对应承运次数合计，按全部命中物流结算单计数，单位次")
    private Long transportCount;

    /**
     * 明细本位币金额合计，缺失异常时为空。
     */
    @ApiModelProperty(value = "金额合计", notes = "组织本位币，币别取 baseCurrency；费用明细 bc_amount 合计，缺失异常时为空")
    private BigDecimal baseAmount;

    /**
     * 明细本位币结算金额合计，缺失异常时为空。
     */
    @ApiModelProperty(value = "结算金额合计", notes = "组织本位币，币别取 baseCurrency；费用明细 bc_settlement_amount 合计，缺失异常时为空")
    private BigDecimal baseSettlementAmount;

    /**
     * 已付分类结算单的本位币结算金额合计。
     */
    @ApiModelProperty(value = "已付金额", notes = "组织本位币，币别取 baseCurrency；满足关联行已付款且有效正付款单已完成的结算金额合计")
    private BigDecimal paidAmount;

    /**
     * 未付分类结算单的本位币结算金额合计。
     */
    @ApiModelProperty(value = "未付金额", notes = "组织本位币，币别取 baseCurrency；结算金额合计减去已付金额")
    private BigDecimal unpaidAmount;

    /**
     * 本位币结算金额合计除以承运次数，本位币每次。
     */
    @ApiModelProperty(value = "平均单价", notes = "组织本位币/次，结算金额合计除以承运次数；底部合计行按 UI 显示横线，不累加行平均单价")
    private BigDecimal averagePrice;

    /**
     * 运输毛重合计，单位 kg，保留六位小数。
     */
    @ApiModelProperty(value = "运输重量合计（kg）", notes = "每次运输的毛重合计，保留六位小数")
    private BigDecimal transportWeight;

    /**
     * 费用明细缺失或本位币金额缺失的结算单数量。
     */
    @ApiModelProperty(value = "费用明细缺失或本位币金额缺失的结算单数量")
    private Long anomalyCount;

    /**
     * 本次查询的组织本位币代码。
     */
    @ApiModelProperty(value = "本位币币别", notes = "当前组织本位币英文代码，用于金额标题；CNY 仅为 UI 示例")
    private String baseCurrency;
}
