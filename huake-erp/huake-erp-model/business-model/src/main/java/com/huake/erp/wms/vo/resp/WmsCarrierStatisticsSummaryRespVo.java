package com.huake.erp.wms.vo.resp;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 按承运商汇总的物流统计记录。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel(value = "WmsCarrierStatisticsSummaryRespVo", description = "承运商分析报表列表记录")
public class WmsCarrierStatisticsSummaryRespVo extends WmsCarrierStatisticsTotalsRespVo {

    /**
     * 承运商 ID，无 ID 时按名称分组并返回 -99。
     */
    @ApiModelProperty(value = "承运商 ID", notes = "有 ID 时按 ID 分组，无 ID 时返回 -99 并按 carrierName 分组")
    private Long carrierId;

    /**
     * 前端行标识，不参与数据库分组。
     */
    @ApiModelProperty(value = "承运商行标识", notes = "有 ID 为 ID:承运商ID，无 ID 为 NAME:承运商名称；仅用于前端行标识")
    private String carrierKey;

    /**
     * 承运商档案编号。
     */
    @ApiModelProperty(value = "承运商编号", notes = "按有效承运商 ID 关联档案取得，无 ID 或档案不存在时为空")
    private String carrierCode;

    /**
     * 承运商名称。
     */
    @ApiModelProperty(value = "承运商", notes = "有 ID 优先显示档案当前名称，否则取组内最新非空单据名称；无 ID 为去除首尾空格的单据名称，空名称返回空字符串供详情传参")
    private String carrierName;
}
