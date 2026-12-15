package com.huake.erp.hr.vo.resp.interview;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.interview.RecruitLabelManage;
import com.huake.erp.hr.vo.resp.recruit.RecruitResumeManageRespVo;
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
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString
@ApiModel("面试管理响应对象")
public class RecruitInterviewMgtRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1919235166545922112L;

    @ApiModelProperty("面试id")
    private Long id;

    @ApiModelProperty("面试编号")
    private String code;

    @ApiModelProperty("面试状态")
    private Integer status;

    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private Integer interviewResult;

    @ApiModelProperty("面试评级")
    private Integer rate;

    @ApiModelProperty("其他评价")
    private String otherAppraise;

    @ApiModelProperty("是否建档")
    private Boolean isFile;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("简历信息")
    private RecruitResumeManageRespVo resume;

    @ApiModelProperty("标签信息")
    private List<RecruitLabelManage> labels;

    @ApiModelProperty("面试记录")
    private List<RecruitInterviewRecordRespVo> records;

}
