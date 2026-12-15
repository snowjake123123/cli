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
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("人才档案请求对象")
public class RecruitTalentFileReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -3521391561444210712L;

    @ApiModelProperty("人才等级")
    private List<Integer> talentLevels;

    @ApiModelProperty("性别")
    private List<Integer> genders;

    @ApiModelProperty("学历")
    private List<Integer> educations;

    @ApiModelProperty("岗位名称ID")
    private List<Long> postIds;

    @ApiModelProperty("创建人id集合")
    private List<Long> createBys;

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

    @ApiModelProperty("组织id")
    private Long orgId;

}
