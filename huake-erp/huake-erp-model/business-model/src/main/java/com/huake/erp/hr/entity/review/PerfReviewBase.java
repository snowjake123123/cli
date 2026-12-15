package com.huake.erp.hr.entity.review;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.model.base.model.BaseModel;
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
 * 绩效复审信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("perf_review_info")
@ApiModel("绩效复审信息实体类")
public class PerfReviewBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -4696939092762179599L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("复审单id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("复审编号")
    private String code;

    @TableField("appeal_time")
    @ApiModelProperty("申诉时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date appealTime;

    @TableField("dept_id")
    @ApiModelProperty("所属部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("所属部门名称")
    private String deptName;

    @TableField("post_id")
    @ApiModelProperty("所属岗位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("所属岗位名称")
    private String postName;

    @TableField("immediate_leader")
    @ApiModelProperty("直属主管id")
    private Long immediateLeader;

    @TableField("immediate_leader_name")
    @ApiModelProperty("直属主管名称")
    private String immediateLeaderName;

    @TableField("entry_time")
    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryTime;

    @TableField("cycle_type")
    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @TableField("cycle_time")
    @ApiModelProperty("考核周期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date cycleTime;

    @TableField("status")
    @ApiModelProperty("复审状态")
    private Integer status;

    @TableField("review_type")
    @ApiModelProperty("复审类型")
    private Integer reviewType;

    @TableField("initial_score")
    @ApiModelProperty("初始评分")
    private String initialScore;

    @TableField("appeal_score")
    @ApiModelProperty("申诉评分")
    private String appealScore;

    @TableField("scheme_id")
    @ApiModelProperty("绩效方案id")
    private Long schemeId;

    @TableField("assess_id")
    @ApiModelProperty("绩效评估id")
    private Long assessId;

    @TableField("assess_code")
    @ApiModelProperty("成绩编号")
    private String assessCode;

    @TableField("assess_title")
    @ApiModelProperty("考核标题")
    private String assessTitle;

    @TableField("appeal_cause")
    @ApiModelProperty("申诉事由")
    private String appealCause;

    @TableField("review_result")
    @ApiModelProperty("复审结果")
    private Boolean reviewResult;

    @TableField("final_score")
    @ApiModelProperty("最终评分")
    private String finalScore;

    @TableField("perf_lvl")
    @ApiModelProperty("绩效等级")
    private String perfLvl;

    @TableField("opinion")
    @ApiModelProperty("复审意见")
    private String opinion;

    @TableField("review_by")
    @ApiModelProperty("复审人id")
    private Long reviewBy;

    @TableField("review_name")
    @ApiModelProperty("复审人姓名")
    private String reviewName;

    @TableField("submit_time")
    @ApiModelProperty("提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField(exist = false)
    @ApiModelProperty("绩效复审关联会议")
    private List<CoConferencePageVo> reviewMeeting;

    @TableField(exist = false)
    @ApiModelProperty("是否可申诉")
    private Boolean isAppeal;

    @TableField("first_review_id")
    @ApiModelProperty("第一次复审id")
    private Long firstReviewId;

    @TableField("first_review_code")
    @ApiModelProperty("第一次复审编号")
    private String firstReviewCode;

}
