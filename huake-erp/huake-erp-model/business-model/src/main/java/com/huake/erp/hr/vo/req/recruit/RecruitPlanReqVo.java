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
 * 招聘计划列表请求对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("招聘计划列表请求对象")
public class RecruitPlanReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7976926102707451058L;

    @ApiModelProperty("分类类型;1：按部门，2：按岗位")
    private Integer deptOrPost;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("开始时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date endTime;

    @ApiModelProperty("岗位名称")
    private List<String> postNames;

    @ApiModelProperty("计划状态")
    private List<Integer> statuses;

    @ApiModelProperty("优先级")
    private List<Integer> priorities;

    @ApiModelProperty("申请人id集合")
    private List<Long> applicantIds;

    @ApiModelProperty("申请部门")
    private List<String> deptNames;

    @ApiModelProperty("计划状态")
    private List<Integer> flowStatus;

    @ApiModelProperty("排序字段枚举")
    private String sortField;

    @ApiModelProperty("排序标识")
    private String sortMark;

    @ApiModelProperty("用户id")
    private Long userId;

}
