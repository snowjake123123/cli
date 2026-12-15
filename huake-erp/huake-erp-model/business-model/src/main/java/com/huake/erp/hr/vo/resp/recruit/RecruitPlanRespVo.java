package com.huake.erp.hr.vo.resp.recruit;

import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.entity.recruit.RecruitPlanInterviewer;
import com.huake.erp.hr.entity.recruit.RecruitPlanJobInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 招聘计划详情响应对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-29
 */
@Getter
@Setter
@ToString
@ApiModel("招聘计划详情响应对象")
public class RecruitPlanRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8819061397720259858L;

    @ApiModelProperty("招聘计划基础信息")
    private RecruitPlanBase planBaseVo;

    @ApiModelProperty("面试设置信息")
    private List<RecruitPlanInterviewer> interviewers;

    @ApiModelProperty("职位信息")
    private RecruitPlanJobInfo jobInfo;

}
