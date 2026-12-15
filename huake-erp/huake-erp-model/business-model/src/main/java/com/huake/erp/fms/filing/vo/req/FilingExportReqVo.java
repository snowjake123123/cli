package com.huake.erp.fms.filing.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.filing.enums.FilingMaterialStatusEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 退税备案库导出参数（列表导出/文件 zip 导出共用，R-22）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FilingExportReqVo {

    @ApiModelProperty("导出范围：ALL-按当前筛选导出全部，SELECTED-仅导出勾选行（勾选时 ids 必传）")
    private String exportScope;

    @ApiModelProperty("勾选行主键 ID 集合，exportScope=SELECTED 时必传")
    private List<Long> ids;

    @ApiModelProperty("关键字，对报关单号、合同协议号、关联销售单号、系统报关单、申报批次模糊匹配")
    private String keyword;

    @ApiModelProperty("逾期漏斗多选：OVERDUE 逾期、NOT_OVERDUE 未逾期，空数组或包含 ALL 表示全部")
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<String> overdueFilter;

    @ApiModelProperty("备案进度漏斗多选：NONE 未完成(0)、PARTIAL 部分完成(1-7)、COMPLETE 全部完成(8)，空数组或包含 ALL 表示全部")
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<String> progressFilter;

    @ApiModelProperty("销售合同状态多选（1 未上传、2 部分上传、3 全部上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> salesContractStatuses;

    @ApiModelProperty("采购合同状态多选（1 未上传、2 部分上传、3 全部上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> purchaseContractStatuses;

    @ApiModelProperty("进项发票状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> vatInvoiceStatuses;

    @ApiModelProperty("报关单证状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> originalsStatuses;

    @ApiModelProperty("收汇凭证状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> receiptStatuses;

    @ApiModelProperty("提运单状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> transportDocStatuses;

    @ApiModelProperty("运单状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> waybillStatuses;

    @ApiModelProperty("退税申报表状态多选（1 未上传、3 已上传），空数组表示全部")
    private List<FilingMaterialStatusEnum> refundSummaryStatuses;

    @ApiModelProperty("日期类型：exportDate-出口日期（默认），declareDate-申报日期")
    private String dateType = "exportDate";

    @ApiModelProperty("筛选开始日期，按 dateType 解释")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateStart;

    @ApiModelProperty("筛选结束日期，按 dateType 解释")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateEnd;
}
