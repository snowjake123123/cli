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
 * 采购订单执行分析报表查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表查询参数")
public class PurchaseExecutionAnalysisReportReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 241596441556145185L;

    @ApiModelProperty(value = "开始时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "结束时间", required = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("部门ID集合")
    private List<Long> deptIds;

    @ApiModelProperty("制单人ID集合")
    private List<Long> createIds;

    @ApiModelProperty(value = "产品分类查询类型：1：金额；2：数量", required = true)
    private Integer categoryQueryType;

    @ApiModelProperty(value = "订单状态查询类型：1：金额；2：数量", required = true)
    private Integer orderQueryType;

    @ApiModelProperty(value = "付款状态查询类型：1：金额；2：数量", required = true)
    private Integer payQueryType;

    @ApiModelProperty("产品分类级数")
    private Integer categoryLevel;

    @ApiModelProperty("制单人漏斗")
    private List<Long> funnelCreateIds;

    @ApiModelProperty("部门漏斗")
    private List<Long> funnelDeptIds;

    @ApiModelProperty("排序类型 产品分类/订单状态/付款状态")
    private Object sortCategory;

    @ApiModelProperty("排序字段 Amount/Num")
    private String sortField;

    @ApiModelProperty("排序标记 ASC/DESC")
    private String sortMark = "DESC";
}
