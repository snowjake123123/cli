package com.huake.erp.hr.vo.req.recruit;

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
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("简历管理列表请求对象")
public class ResumeManageReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 1350839946121734457L;

    @ApiModelProperty("开始时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date endTime;

    @ApiModelProperty("面试状态")
    private Integer interviewStatus;

    @ApiModelProperty("招聘职位")
    private List<String> postNames;

    @ApiModelProperty("求职状态")
    private List<Integer> seekStatuses;

    @ApiModelProperty("性别")
    private List<Integer> genders;

    @ApiModelProperty("学历")
    private List<Integer> educations;

    @ApiModelProperty("排序字段枚举")
    private String sortField;

    @ApiModelProperty("排序标识")
    private String sortMark;

    @ApiModelProperty("分类名称")
    private String category;

    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @ApiModelProperty("简历id")
    private Long resumeId;

}
