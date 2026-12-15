package com.huake.erp.report.vo.resp.purchase;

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
 * 供货商分析报表查询参数
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表查询参数")
public class PurchaseSupplierProcurementReportParam extends PageVO {

    @Serial
    private static final long serialVersionUID = 222487233273218318L;

    /**
     * 开始时间。
     */
    @ApiModelProperty(value = "开始时间，不传默认包含当天的最近90天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 结束时间。
     */
    @ApiModelProperty(value = "结束时间，不传默认当天")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    /**
     * 同比开始时间。
     */
    @ApiModelProperty(value = "同比开始时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date yoyStartTimeStartTime;

    /**
     * 同比结束时间。
     */
    @ApiModelProperty(value = "同比结束时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date yoyStartTimeEndTime;

    /**
     * 环比开始时间。
     */
    @ApiModelProperty(value = "环比开始时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date ltyStartTimeStartTime;

    /**
     * 环比结束时间。
     */
    @ApiModelProperty(value = "环比结束时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date ltyStartTimeEndTime;

    /**
     * 趋势年份。
     */
    @ApiModelProperty(value = "趋势年份", required = true)
    private Integer trendYear;

    /**
     * 供货商ids集合。
     */
    @ApiModelProperty("供货商ids集合")
    private List<Long> supplierIds;

    /**
     * 产品ids集合。
     */
    @ApiModelProperty("产品ids集合")
    private List<String> pdIds;

    /**
     * 产品名称集合。
     */
    @ApiModelProperty("产品名称集合")
    private List<String> pdNames;

    /**
     * 产品型号名称集合。
     */
    @ApiModelProperty("产品型号名称集合")
    private List<String> pdModelNames;

    /**
     * 漏斗查询供货商ids集合。
     */
    @ApiModelProperty("漏斗查询供货商ids集合")
    private List<Long> funnelSupplierIds;

    /**
     * 漏斗查询产品ids集合。
     */
    @ApiModelProperty("漏斗查询产品ids集合")
    private List<Long> funnelPdIds;

    /**
     * 排序list。
     */
    @ApiModelProperty("排序list")
    private List<PurchasestParam> sortList;

    /**
     * 部门ID集合。
     */
    @ApiModelProperty("部门ID集合")
    private List<Long> deptIds;

    /**
     * 制单人ID集合。
     */
    @ApiModelProperty("制单人ID集合")
    private List<Long> createIds;

    /**
     * 产品类型 1,按产品数量 2,按产品金额 3,按产品均价。
     */
    @ApiModelProperty("产品类型 1,按产品数量 2,按产品金额 3,按产品均价")
    private Long pdType;


    /**
     * 概览及明细必传的单个供货商ID。
     */
    @ApiModelProperty("概览及明细必传的单个供货商ID")
    private Long supplierId;

    /**
     * 采购订单单据状态筛选值。
     */
    @ApiModelProperty("采购订单明细单据状态筛选值")
    private List<Integer> orderStatus;

    /**
     * 采购订单审核状态筛选值。
     */
    @ApiModelProperty("采购订单明细审核状态筛选值")
    private List<Integer> flowState;

    /**
     * 采购订单入库状态筛选值。
     */
    @ApiModelProperty("采购订单明细入库状态筛选值")
    private List<Integer> entryStatus;

    /**
     * 采购订单付款状态筛选值。
     */
    @ApiModelProperty("采购订单明细付款状态筛选值")
    private List<Integer> paymentStatus;

    /**
     * 采购订单收票状态筛选值。
     */
    @ApiModelProperty("采购订单明细收票状态筛选值")
    private List<Integer> invoiceStatus;

    /**
     * 售后服务单处理状态筛选值。
     */
    @ApiModelProperty("销售售后订单明细处理状态筛选值")
    private List<Integer> billStatus;
}
