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
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("录取通知列表请求实体类")
public class RecruitOfferLetterReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7235341228841158356L;

    @ApiModelProperty("分类-部门id")
    private Long deptId;

    @ApiModelProperty("分类-岗位id")
    private Long postId;

    @ApiModelProperty("offer状态")
    private List<Integer> statuses;

    @ApiModelProperty("岗位名称")
    private List<String> postNames;

    @ApiModelProperty("性别")
    private List<Integer> genders;

    @ApiModelProperty("学历")
    private List<Integer> educations;

    @ApiModelProperty("开始时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date endTime;

    @ApiModelProperty("排序字段枚举")
    private String sortField;

    @ApiModelProperty("排序标识")
    private String sortMark = "DESC";

}
