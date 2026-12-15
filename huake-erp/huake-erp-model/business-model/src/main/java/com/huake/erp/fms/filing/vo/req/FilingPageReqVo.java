package com.huake.erp.fms.filing.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.filing.enums.FilingMaterialStatusEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 退税备案库分页查询参数。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FilingPageReqVo extends PageVO {

    @ApiModelProperty("关键字，对报关单号、合同协议号、关联销售单号、系统报关单、申报批次模糊匹配")
    private String keyword;

    @ApiModelProperty("日期类型：exportDate-出口日期（默认），declareDate-申报日期")
    private String dateType = "exportDate";

    @ApiModelProperty("筛选开始日期，按 dateType 解释")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateStart;

    @ApiModelProperty("筛选结束日期，按 dateType 解释")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateEnd;

    @ApiModelProperty("逾期漏斗多选：OVERDUE 逾期、NOT_OVERDUE 未逾期，空数组或包含 ALL 表示全部")
    private List<String> overdueFilter;

    @ApiModelProperty("备案进度漏斗多选：NONE 未完成(0)、PARTIAL 部分完成(1-7)、COMPLETE 全部完成(8)，空数组或包含 ALL 表示全部")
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

    @ApiModelProperty("勾选行主键 ID 集合，勾选导出用，可选")
    private List<Long> ids;

    @ApiModelProperty("导出范围：ALL-全部，SELECTED-勾选，列表导出用")
    private String exportScope;
}
