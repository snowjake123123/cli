package com.huake.erp.hr.entity.review;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-23
 */
@Getter
@Setter
@ToString
@TableName("perf_review_meeting")
@ApiModel("绩效复审关联会议信息表")
public class PerfReviewMeeting implements Serializable {
    @Serial
    private static final long serialVersionUID = -5993736685091038093L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("review_id")
    @ApiModelProperty("复审id")
    private Long reviewId;

    @TableField("conference_id")
    @ApiModelProperty("会议id")
    private Long conferenceId;

}
