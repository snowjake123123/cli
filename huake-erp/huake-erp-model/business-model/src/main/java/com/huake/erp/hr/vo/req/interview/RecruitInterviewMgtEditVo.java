package com.huake.erp.hr.vo.req.interview;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-04
 */
@Getter
@Setter
@ToString
@ApiModel("面试管理基本信息-修改")
public class RecruitInterviewMgtEditVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3341860567271592384L;

    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private Integer interviewResult;

    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @ApiModelProperty("面试评级")
    private Integer rate;

    @ApiModelProperty("其他评价")
    private String otherAppraise;

    @ApiModelProperty("标签")
    private List<Long> labelIds;

}
