package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 绩效指标-分页查询条件
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PerfIndicatorBaseInfoPageReqVo", description = "绩效指标-分页查询条件")
public class PerfIndicatorBaseInfoPageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5068895411420961534L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("考核指标分类ID")
    private Long categoryId;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty(value = "考核类型;1：岗位考核，2：部门考核")
    private List<Integer> appraisalTypeList;

    @ApiModelProperty(value = "考核类型;考核规则;0：按权重，1：按分值")
    private List<Integer> appraisalRuleList;

    @ApiModelProperty(value = "考核周期;1：月度，2：季度，3：年度")
    private List<Integer> appraisalCycleList;

    @ApiModelProperty(value = "指标性质;1：定性指标，2：定量指标")
    private List<Integer> propertyList;

    @ApiModelProperty(value = "指标状态;0：禁用，1：启用")
    private List<Integer> statusList;

    @ApiModelProperty(value = "创建时间排序 asc 升序 desc 降序")
    private String createDateSort;

    @ApiModelProperty(value = "指标分类集合")
    private List<Long> categoryIdList;

    @ApiModelProperty(value = "考核对象ids", hidden = true)
    private Set<Long> objIds = new HashSet<>();

    @ApiModelProperty("创建人ID")
    private Long createBy;

}
