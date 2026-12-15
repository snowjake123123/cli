package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 被考核人分页请求数据
 *
 * @author heyangyang
 * @since 2024-08-21
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@ApiModel(value = "PerfEvaluationPageSelVo", description = "被考核人分页请求数据")
public class PerfEvaluationPageSelVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 6795080806675841463L;

    @ApiModelProperty("访问类型 1、我的 2、待我评审的 3、全部")
    private Integer type;

    @ApiModelProperty(value = "当前登录人id", hidden = true)
    private Long userId;

    @ApiModelProperty("绩效评估状态 0 未评估 1 评估中 2 已评估 3 已逾期 4 已确认 5 已归档 6 已作废")
    private List<Integer> evaluationStatusList;

    @ApiModelProperty("申诉状态： 0 未申诉 1 申诉中 2 已申诉")
    private List<Integer> appealStatusList;

    @ApiModelProperty("所属部门")
    private List<String> deptNameList;

    @ApiModelProperty("选中需要导出的评估ID")
    @JsonProperty("ids")
    private List<Long> evaluationIds;

    @ApiModelProperty("所属岗位")
    private List<String> postNameList;

    @ApiModelProperty("被考核人名称")
    private List<Long> assessorIdList;

    @ApiModelProperty("评估人名称集合")
    private List<Long> appraiserIdList;

    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private List<Integer> cycleTypeList;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("截止日期排序 asc 升序 desc 降序")
    private String failureDateSort;

    @ApiModelProperty("评估期排序 asc 升序 desc 降序")
    private String evaluationDateSort;
    
    @ApiModelProperty("考核系数")
    private List<BigDecimal> examineCoefficientList;
    
    @ApiModelProperty(value = "考核系数是否含空", hidden = true)
    private Integer hasNullCoefficient = 0;
}
