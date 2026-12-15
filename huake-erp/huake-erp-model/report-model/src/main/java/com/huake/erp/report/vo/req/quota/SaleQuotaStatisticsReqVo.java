package com.huake.erp.report.vo.req.quota;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 销售目标明细、概览报表查询参数
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Data
@ApiModel(value = "SaleQuotaStatisticsReqVo", description = "销售目标明细、概览报表查询参数")
public class SaleQuotaStatisticsReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -5141206646552212615L;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("用户id集合")
    private List<Long> userIds;

    @ApiModelProperty("员工目标状态：0正常，1已离职，2已调岗")
    private List<Integer> empStatuses;
    
    @ApiModelProperty(value = "部门id集合", hidden = true)
    private Set<Long> deptIds;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("月份：1-12，0表示全部")
    private Integer month;

    @ApiModelProperty("季度：1-4，0表示全部")
    private Integer quarter;
    
    @ApiModelProperty("未分配目标排序：0-正序，1-倒序")
    private Integer unassignedQuotaSort;
    
    @ApiModelProperty("业绩目标排序：0-正序，1-倒序")
    private Integer performanceQuotaSort;
    
    @ApiModelProperty("实收金额排序：0-正序，1-倒序")
    private Integer receiveTotalSort;
    
    @ApiModelProperty("业绩完成率排序：0-正序，1-倒序")
    private Integer performanceCompleteRateSort;
    
    @ApiModelProperty("挑战目标排序：0-正序，1-倒序")
    private Integer challengeQuotaSort;
    
    @ApiModelProperty("挑战完成率排序：0-正序，1-倒序")
    private Integer challengeCompleteRateSort;
    
    @ApiModelProperty("成本目标：0-正序，1-倒序")
    private Integer costQuotaSort;
}
