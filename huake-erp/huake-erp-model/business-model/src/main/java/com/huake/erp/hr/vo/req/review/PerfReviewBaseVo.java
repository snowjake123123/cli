package com.huake.erp.hr.vo.req.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.review.PerfReviewMeeting;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel("绩效复审")
public class PerfReviewBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -9018030096372402599L;

    @ApiModelProperty("复审编号")
    private String code;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.appealTime}")
    @ApiModelProperty("申诉时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date appealTime;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.deptName}")
    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("所属岗位id")
    private Long postId;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.postName}")
    @ApiModelProperty("所属岗位名称")
    private String postName;

    @ApiModelProperty("直属主管id")
    private Long immediateLeader;

    @ApiModelProperty("直属主管名称")
    private String immediateLeaderName;

    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryTime;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.cycleType}")
    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.cycleTime}")
    @ApiModelProperty("考核周期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date cycleTime;

    @ApiModelProperty("复审状态")
    private Integer status;

    @ApiModelProperty("复审类型")
    private Integer reviewType;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.initialScore}")
    @ApiModelProperty("初始评分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal initialScore;

    @ApiModelProperty("申诉评分")
    private String appealScore;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.schemeId}")
    @ApiModelProperty("绩效方案id")
    private Long schemeId;

    @NotNull(message = "{NotNull.PerfReviewBaseVo.assessId}")
    @ApiModelProperty("绩效评估id")
    private Long assessId;

    @NotBlank(message = "{NotBlank.PerfReviewBaseVo.assessCode}")
    @ApiModelProperty("成绩编号")
    private String assessCode;

    @NotBlank(message = "{NotBlank.PerfReviewBaseVo.assessTitle}")
    @ApiModelProperty("考核标题")
    private String assessTitle;

    @NotBlank(message = "{NotBlank.PerfReviewBaseVo.appealCause}", groups = {ProcessSubmitGroup.class})
    @ApiModelProperty("申诉事由")
    private String appealCause;

    @ApiModelProperty("最终评分")
    private String finalScore;

    @ApiModelProperty("绩效等级")
    private String perfLvl;

    @ApiModelProperty("复审结果")
    private Boolean reviewResult;

    @ApiModelProperty("复审意见")
    private String opinion;

    @ApiModelProperty("复审人id")
    private Long reviewBy;

    @ApiModelProperty("复审人姓名")
    private String reviewName;

    @ApiModelProperty("提交时间")
    private Date submitTime;

    @ApiModelProperty("绩效复审关联会议")
    private List<PerfReviewMeeting> reviewMeeting;

    @ApiModelProperty("考核系数")
    private BigDecimal examineCoefficient;

    @ApiModelProperty("文件信息 objType = 167")
    private BizFileReq fileReq;

    @ApiModelProperty("第一次复审id")
    private Long firstReviewId;

    @ApiModelProperty("第一次复审编号")
    private String firstReviewCode;

}
