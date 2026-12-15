package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 消费台账年度KPI汇总VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("消费台账年度KPI汇总")
public class AdConsumptionSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("累计消耗总额（累计均摊 + 累计实际）")
    private BigDecimal totalConsumption;

    @ApiModelProperty("累计均摊消耗（年度内月度台账均摊消耗合计）")
    private BigDecimal totalAmortized;

    @ApiModelProperty("累计实际消耗（年度内月度台账实际消耗合计）")
    private BigDecimal totalActualConsumption;

    @ApiModelProperty("累计曝光量")
    private Long totalImpressions;

    @ApiModelProperty("累计点击数")
    private Long totalClicks;

    @ApiModelProperty("累计询盘数")
    private Integer totalInquiries;

    @ApiModelProperty("平均点击成本(CPC)（累计实际消耗 / 累计点击量）")
    private BigDecimal avgCpc;

    @ApiModelProperty("平均询盘成本（累计实际消耗 / 累计询盘数）")
    private BigDecimal avgInquiryCost;

    @ApiModelProperty("平均获客成本(CAC)（累计实际消耗 / 累计新增客户）")
    private BigDecimal avgCAC;

    @ApiModelProperty("转化漏斗转化率（询盘量/曝光量）")
    private BigDecimal funnelConvRate;

    @ApiModelProperty("统计周期描述")
    private String periodDesc;

    @ApiModelProperty("渠道名称")
    private String channelName;
}
