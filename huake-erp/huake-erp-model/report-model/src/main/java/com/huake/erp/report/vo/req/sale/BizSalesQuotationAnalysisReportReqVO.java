package com.huake.erp.report.vo.req.sale;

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
 * 销售报价分析表查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售报价分析表查询参数")
public class BizSalesQuotationAnalysisReportReqVO extends PageVO {
    @Serial
    private static final long serialVersionUID = -914580050142718012L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("部门id")
    private List<Long> deptIds;

    @ApiModelProperty("报价人id")
    private List<Long> userIds;

    @ApiModelProperty("漏斗-单据类型")
    private List<Integer> quotationTypes;

    @ApiModelProperty("排序标记")
    private String sortMark = "DESC";

    @ApiModelProperty("排序字段")
    private Integer sortFields;

    @ApiModelProperty("权限-用户id")
    private List<Long> authUserIds;

}
