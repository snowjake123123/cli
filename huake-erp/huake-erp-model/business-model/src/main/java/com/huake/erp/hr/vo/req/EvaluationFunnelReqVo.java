package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 绩效评估漏斗筛选条件
 *
 * @author heyangyang
 * @since 2024-08-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "EvaluationFunnelReqVo", description = "绩效评估漏斗筛选条件")
public class EvaluationFunnelReqVo extends KeywordVo {

    @ApiModelProperty("访问类型 1、我的 2、待我评审的 3、全部")
    private Integer type;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty(value = "用户id", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "字段信息", hidden = true)
    private String columnName;

    @ApiModelProperty("绩效评估状态 0 未评估 1 评估中 2 已评估 3 已逾期 4 已确认 5 已归档 6 已作废")
    private List<Integer> evaluationStatusList;

}
