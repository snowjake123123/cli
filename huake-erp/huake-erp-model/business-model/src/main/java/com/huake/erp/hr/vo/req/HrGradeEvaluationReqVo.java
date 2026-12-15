package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 职级评估分页查询请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationReqVo", description = "职级评估分页查询请求")
public class HrGradeEvaluationReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估状态筛选")
    private List<Integer> statuses;

    @ApiModelProperty(value = "所属部门漏斗过滤")
    private List<Long> deptIds;

    @ApiModelProperty(value = "岗位漏斗过滤")
    private List<Long> postIds;

    @ApiModelProperty(value = "申请类型漏斗过滤")
    private List<Integer> applicationTypes;

    @ApiModelProperty(value = "评估周期漏斗过滤")
    private List<Integer> evaluationCycles;

    @ApiModelProperty(value = "评估负责人漏斗过滤")
    private List<Long> responsibleIds;

    @ApiModelProperty("审核状态筛选")
    private List<Integer> flowStatuses;

    @ApiModelProperty("我的筛选类型：1-待我处理，2-我参与的，null-全部")
    private Integer myType;

    @ApiModelProperty("开始时间")
    private Date startDate;

    @ApiModelProperty("结束时间")
    private Date endDate;
}
