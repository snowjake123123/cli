package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;

import java.util.Date;
import java.util.List;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 承运商统计及物流结算明细查询条件。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel(value = "WmsCarrierStatisticsReqVo", description = "承运商分析报表及承运商物流明细查询条件")
public class WmsCarrierStatisticsReqVo extends PageVO {

    /**
     * 列表单据日期开始。
     */
    @ApiModelProperty(value = "结算日期开始", notes = "物流结算单单据日期，yyyy-MM-dd；不传则不限制开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 列表单据日期结束。
     */
    @ApiModelProperty(value = "结算日期结束", notes = "物流结算单单据日期，yyyy-MM-dd，包含结束当天；不传则不限制结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    /**
     * 抽屉追加的单据日期开始，与列表日期取交集。
     */
    @ApiModelProperty(value = "详情单据日期开始", notes = "yyyy-MM-dd，与主列表结算日期取交集")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date detailStartTime;

    /**
     * 抽屉追加的单据日期结束，与列表日期取交集。
     */
    @ApiModelProperty(value = "详情单据日期结束", notes = "yyyy-MM-dd，与主列表结算日期取交集，包含结束当天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date detailEndTime;

    /**
     * 抽屉物流结算单号或源单单号关键字。
     */
    @ApiModelProperty(value = "物流结算单号、源单单号", notes = "详情搜索关键字，支持模糊匹配，忽略首尾空格")
    private String detailKeyword;

    /**
     * 承运商分类 ID 集合，包含所选分类及全部下级；未传或空集合时不按分类限制范围。
     */
    @ApiModelProperty(value = "承运商分类", notes = "分类 ID 多选，包含所选分类及全部下级；未传或空集合不按分类筛选")
    private List<Long> categoryIds;

    /**
     * 有 ID 承运商的筛选集合，与无 ID 名称集合取并集。
     */
    @ApiModelProperty(value = "承运商", notes = "有 ID 承运商的正整数 ID 多选；与 carrierNames 取并集")
    private List<Long> carrierIds;

    /**
     * 无 ID 承运商的名称筛选集合。
     */
    @ApiModelProperty(value = "无 ID 承运商", notes = "物流结算单承运商名称多选，去除首尾空格；仅匹配无 ID 单据，与 carrierIds 取并集；空名称使用空字符串")
    private List<String> carrierNames;

    /**
     * 运输方式 ID，空值使用 -99。
     */
    @ApiModelProperty(value = "运输方式", notes = "运输方式 ID 多选，空值使用 -99")
    private List<Long> transportIds;

    /**
     * 结算类型 ID，空值使用 -99。
     */
    @ApiModelProperty(value = "结算类型", notes = "结算类型 ID 多选，空值使用 -99")
    private List<Long> settlementMethodIds;

    /**
     * 源单类型：9 销售出库、11 采购入库、25 快递、114 委外出库、116 退货入库、117 退货出库。
     */
    @ApiModelProperty(value = "源单类型", notes = "多选：9 销售出库单、11 采购入库单、25 快递运输单、114 委外出库单、116 退货入库单、117 退货出库单")
    private List<Integer> sourceBillTypes;

    /**
     * 发货类型：1 工厂直发、2 非工厂直发、-99 空。
     */
    @ApiModelProperty(value = "发货类型", notes = "多选：1 工厂直发、2 非工厂直发、-99 空")
    private List<Integer> shippingTypes;

    /**
     * 源单原币代码，空值使用 -99。
     */
    @ApiModelProperty(value = "币别", notes = "物流结算单原币英文代码多选，不改变报表本位币；空值使用 -99")
    private List<String> currencies;

    /**
     * 报表付款分类：1 已付、3 未付。
     */
    @ApiModelProperty(value = "付款状态", notes = "多选：1 已付款、3 未付款；与报表已付金额使用同一联合状态判断")
    private List<Integer> paymentStatuses;

    /**
     * 详情承运商 ID，三个详情接口必填；无 ID 分组为 -99。
     */
    @ApiModelProperty(value = "承运商 ID", notes = "三个详情接口必填，取主列表行 carrierId；正整数按 ID 查询，-99 时必须同时传 carrierName")
    private Long carrierId;

    /**
     * 无 ID 详情分组的原始承运商名称。
     */
    @ApiModelProperty(value = "承运商名称", notes = "carrierId=-99 时必填，取主列表行 carrierName，去除首尾空格后精确匹配；空名称传空字符串，不能传页面空值文案；有 ID 时忽略")
    private String carrierName;

    /**
     * 当前请求是否使用英文名称，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(value = "当前请求是否使用英文名称，由服务端设置", hidden = true)
    private Boolean english;

    /**
     * 本次查询组织本位币，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(value = "本次查询组织本位币，由服务端设置", hidden = true)
    private String baseCurrency;

    /**
     * 查询开始时的本位币会话版本，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(value = "查询开始时的本位币会话版本，由服务端设置", hidden = true)
    private String currencySessionVersion;

    /**
     * 详情漏斗类型，由服务端校验后用于查询。
     */
    @ApiModelProperty(value = "筛选项类型", notes = "详情筛选项接口必填：transport 运输方式、settlement 结算类型、source 源单类型",
            allowableValues = "transport,settlement,source")
    private String funnelField;

    /**
     * 枚举漏斗按当前语言关键字匹配的值，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(value = "枚举漏斗按当前语言关键字匹配的值，由服务端设置", hidden = true)
    private List<String> funnelMatchValues;

    /**
     * 漏斗关键字是否匹配国际化空值文案，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(value = "漏斗关键字是否匹配国际化空值文案，由服务端设置", hidden = true)
    private Boolean funnelMatchNull;
}
