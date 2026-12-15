package com.huake.erp.hr.vo.req.recruit;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.hr.entity.recruit.RecruitPlanInterviewer;
import com.huake.erp.hr.entity.recruit.RecruitPlanJobInfo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-27
 */
@Getter
@Setter
@ToString
@ApiModel("招聘计划信息")
public class RecruitPlanInfoVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3496686738229651617L;

    @ApiModelProperty("基础信息")
    @Valid
    private RecruitPlanBaseVo planBaseVo;

    @ApiModelProperty("面试设置信息")
    private List<RecruitPlanInterviewer> interviewers;

    @ApiModelProperty("职位信息")
    @Valid
    private RecruitPlanJobInfo jobInfo;

    @ApiModelProperty("文件入参对象")
    @TableField(exist = false)
    private BizFileReq fileReq;

}
