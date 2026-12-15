package com.huake.erp.hr.vo.req.interview;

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
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("面试管理列表查询参数")
public class RecruitInterviewMgtReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 4247824897229808048L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("面试状态")
    private List<Integer> status;

    @ApiModelProperty("面试类型")
    private List<Integer> interviewTypes;

    @ApiModelProperty("岗位名称")
    private List<String> postNames;

    @ApiModelProperty("性别")
    private List<Integer> genders;

    @ApiModelProperty("学历")
    private List<Integer> educations;

    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private List<Integer> interviewResults;

    @ApiModelProperty("排序字段枚举")
    private Integer sortFieldVal;

    @ApiModelProperty(value = "排序字段", hidden = true)
    private String sortField;

    @ApiModelProperty("排序标识")
    private String sortMark;

}
