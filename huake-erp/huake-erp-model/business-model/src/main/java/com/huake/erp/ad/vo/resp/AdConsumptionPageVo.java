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
 * 广告消费台账月度数据响应VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("消费台账月度数据响应")
public class AdConsumptionPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("记录ID")
    private Long consumptionId;

    @ApiModelProperty("渠道名称（主关联字段，取自客户来源辅助资料）")
    private String channelName;

    @ApiModelProperty("店铺名称（由 shopAccountId 关联渠道店铺配置回填）")
    private String shopName;

    @ApiModelProperty("店铺账号ID（同渠道多店铺时区分数据）")
    private String shopAccountId;

    @ApiModelProperty("年份")
    private Integer statYear;

    @ApiModelProperty("月份")
    private Integer statMonth;

    @ApiModelProperty("展现量")
    private Long impressions;

    @ApiModelProperty("点击量")
    private Long clicks;

    @ApiModelProperty("询盘量")
    private Integer inquiryCount;

    @ApiModelProperty("点击率(%)")
    private BigDecimal ctr;

    @ApiModelProperty("展现点击率(%)")
    private BigDecimal searchCtr;

    @ApiModelProperty("新客点击率(%)")
    private BigDecimal newCustomerCtr;

    @ApiModelProperty("新增线索数")
    private Integer newLeadCount;

    @ApiModelProperty("新增客户数")
    private Integer newCustomerCount;

    @ApiModelProperty("新增联系人数")
    private Integer newContactCount;

    @ApiModelProperty("新客咨询户均成本")
    private BigDecimal avgNewCustomerCost;

    @ApiModelProperty("平均点击成本(CPC)")
    private BigDecimal cpc;

    @ApiModelProperty("单次咨询成本")
    private BigDecimal consultationCost;

    @ApiModelProperty("平均获客成本(CAC)")
    private BigDecimal cac;

    @ApiModelProperty("均摊消耗（从广告台账按月汇总，实时计算）")
    private BigDecimal amortizedConsumption;

    @ApiModelProperty("预算执行金额")
    private BigDecimal budgetExecuted;

    @ApiModelProperty("实际消耗金额")
    private BigDecimal actualConsumption;

    @ApiModelProperty("本月预算合计")
    private BigDecimal monthlyBudget;
}
