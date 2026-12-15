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
 * 采购订单分析报表查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单分析报表查询参数")
public class PurchaseOrderAnalysisReportReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 241596441556145185L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("部门ID集合")
    private List<Long> deptIds;

    @ApiModelProperty("制单人ID集合")
    private List<Long> createIds;

    @ApiModelProperty("趋势查询类型：1：金额；2：数量")
    private Integer trendQueryType;

    @ApiModelProperty("趋势查询时间（年）")
    private Integer trendQueryTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("制单人名称集合")
    private List<String> createNames;

    @ApiModelProperty("漏斗查询部门ID集合")
    private List<Long> funnelDeptIds;

    @ApiModelProperty("排序字段")
    private String sortField;

    @ApiModelProperty("排序标记")
    private String sortMark = "DESC";
}
