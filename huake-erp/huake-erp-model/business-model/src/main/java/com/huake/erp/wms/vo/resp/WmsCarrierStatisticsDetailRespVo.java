package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.util.Date;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 一张物流结算单的费用明细聚合记录。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel(value = "WmsCarrierStatisticsDetailRespVo", description = "承运商物流明细列表记录，一张物流结算单一行")
public class WmsCarrierStatisticsDetailRespVo {

    /**
     * 物流结算单 ID。
     */
    @ApiModelProperty(value = "物流结算单 ID")
    private Long settlementId;

    /**
     * 承运商 ID，无 ID 时返回 -99。
     */
    @ApiModelProperty(value = "承运商 ID，无 ID 时返回 -99")
    private Long carrierId;

    /**
     * 物流结算单编号。
     */
    @ApiModelProperty(value = "物流结算单号")
    private String billCode;

    /**
     * 物流结算单单据日期，Asia/Shanghai。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "单据日期", notes = "物流结算单单据日期，yyyy-MM-dd，Asia/Shanghai")
    private Date billDate;

    /**
     * 源单 ID。
     */
    @ApiModelProperty(value = "源单 ID")
    private Long sourceBillId;

    /**
     * 源单编号。
     */
    @ApiModelProperty(value = "源单单号")
    private String sourceBillCode;

    /**
     * 源单类型，BizSourceBillTypeEnum。
     */
    @ApiModelProperty(value = "源单类型，BizSourceBillTypeEnum")
    private Integer sourceBillType;

    /**
     * 源单类型当前语言名称。
     */
    @ApiModelProperty(value = "源单类型", notes = "当前语言的单据类型名称")
    private String sourceBillTypeName;

    /**
     * 运输方式 ID，空值使用 -99。
     */
    @ApiModelProperty(value = "运输方式 ID，空值使用 -99")
    private Long transportId;

    /**
     * 运输方式当前语言名称。
     */
    @ApiModelProperty(value = "运输方式", notes = "当前语言名称")
    private String transportName;

    /**
     * 结算类型 ID，空值使用 -99。
     */
    @ApiModelProperty(value = "结算类型 ID，空值使用 -99")
    private Long settlementMethodId;

    /**
     * 结算类型名称。
     */
    @ApiModelProperty(value = "结算类型")
    private String settlementMethodName;

    /**
     * 发货类型：1 工厂直发、2 非工厂直发、-99 空。
     */
    @ApiModelProperty(value = "发货类型：1 工厂直发、2 非工厂直发、-99 空")
    private Integer shippingType;

    /**
     * 该单费用明细原币金额合计。
     */
    @ApiModelProperty(value = "金额", notes = "该单费用明细 amount 合计，使用 currency 原币")
    private BigDecimal amount;

    /**
     * 该单费用明细本位币金额合计。
     */
    @ApiModelProperty(value = "本币金额", notes = "该单费用明细 bc_amount 合计，标题币别取 baseCurrency")
    private BigDecimal baseAmount;

    /**
     * 该单费用明细原币结算金额合计。
     */
    @ApiModelProperty(value = "结算金额", notes = "该单费用明细 settlement_amount 合计，使用 currency 原币")
    private BigDecimal settlementAmount;

    /**
     * 该单费用明细本位币结算金额合计。
     */
    @ApiModelProperty(value = "本币结算金额", notes = "该单费用明细 bc_settlement_amount 合计，标题币别取 baseCurrency")
    private BigDecimal baseSettlementAmount;

    /**
     * 源单原币代码。
     */
    @ApiModelProperty(value = "币别", notes = "物流结算单原币英文代码")
    private String currency;

    /**
     * 本次查询的组织本位币代码。
     */
    @ApiModelProperty(value = "本位币币别", notes = "当前组织本位币英文代码，用于本币金额、本币结算金额标题")
    private String baseCurrency;

    /**
     * 联合状态判断得到的付款分类：1 已付、3 未付。
     */
    @ApiModelProperty(value = "付款状态", notes = "联合状态判断：1 已付款、3 未付款")
    private Integer paymentStatus;

    /**
     * 本次运输毛重，单位 kg，保留六位小数。
     */
    @ApiModelProperty(value = "运输重量（kg）", notes = "本次运输毛重，保留六位小数，取不到时为空")
    private BigDecimal transportWeight;

    /**
     * 是否存在费用明细或本位币字段缺失。
     */
    @ApiModelProperty(value = "是否存在费用明细或本位币字段缺失")
    private Boolean dataAnomaly;
}
