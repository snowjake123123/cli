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
 * 职级申请分页查询请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationReqVo", description = "职级申请分页查询请求")
public class HrGradeApplicationReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("审批状态筛选")
    private List<Integer> flowStatuses;

    @ApiModelProperty(value = "所属部门漏斗过滤")
    private List<Long> deptIds;

    @ApiModelProperty(value = "申请类型漏斗过滤")
    private List<Integer> applicationTypes;

    @ApiModelProperty(value = "评估周期漏斗过滤")
    private List<Integer> evaluationCycles;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;

    @ApiModelProperty("开始时间")
    private Date startDate;

    @ApiModelProperty("结束时间")
    private Date endDate;
}
