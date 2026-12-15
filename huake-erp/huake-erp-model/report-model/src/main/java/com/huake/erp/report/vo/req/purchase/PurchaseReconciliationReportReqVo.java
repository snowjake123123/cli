package com.huake.erp.report.vo.req.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 采购对账报表请求参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-21
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购对账报表请求参数")
public class PurchaseReconciliationReportReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 3536089552142748598L;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("排序标记")
    private String sortFlag = "DESC";

    @ApiModelProperty("排序字段")
    private String sortField;

    @ApiModelProperty("漏斗-单据状态")
    private List<Integer> orderStatuses;

    @ApiModelProperty("漏斗-制单人")
    private List<String> createNames;

    @ApiModelProperty("漏斗-采购部门")
    private List<Long> deptIds;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private List<Integer> paymentStatuses;

    @ApiModelProperty("漏斗-入库状态")
    private List<Integer> entryStatuses;

    /**
     * 收票状态：1未收票、2部分收票、3已收票、4无需收票。
     */
    @ApiModelProperty("收票状态：1未收票、2部分收票、3已收票、4无需收票")
    private List<Integer> invoiceStatuses;

    @ApiModelProperty("制单人id")
    private List<Long> createIds;

}
