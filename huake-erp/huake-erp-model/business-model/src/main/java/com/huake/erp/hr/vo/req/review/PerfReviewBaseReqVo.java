package com.huake.erp.hr.vo.req.review;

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
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("查询参数")
public class PerfReviewBaseReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -4054780143583613830L;

    @ApiModelProperty("复审id集合")
    private List<Long> ids;

    @ApiModelProperty("复审状态")
    private List<Integer> status;

    @ApiModelProperty("复审类型")
    private List<Integer> reviewTypes;

    @ApiModelProperty("申诉人")
    private List<Long> createBy;

    @ApiModelProperty("部门")
    private List<String> deptNames;

    @ApiModelProperty("岗位")
    private List<String> postNames;

    @ApiModelProperty("复审人")
    private List<Long> reviewBys;

    @ApiModelProperty("排序标记类型(申诉时间：appeal_time，截止时间：deadline)")
    private String sortMarkField;

    @ApiModelProperty("排序标记(asc:正序，desc：倒序)")
    private String sortMark;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "数据权限", hidden = true)
    private Set<Long> authUserIds;

    @ApiModelProperty(value = "当前登陆人id", hidden = true)
    private Long currentUserId;

    @ApiModelProperty(value = "是否是全部数据权限, 0:不是，1：是", hidden = true)
    private Integer isAll;

}
