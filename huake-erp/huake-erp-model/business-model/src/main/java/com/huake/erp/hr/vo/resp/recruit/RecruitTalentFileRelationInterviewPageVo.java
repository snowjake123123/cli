package com.huake.erp.hr.vo.resp.recruit;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 人才档案关联信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString
@ApiModel("人才档案关联面试记录响应实体类")
public class RecruitTalentFileRelationInterviewPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8358201538891013670L;

    @ApiModelProperty("面试id")
    private Long id;

    @ApiModelProperty("面试编号")
    private String code;

    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private Integer interviewResult;

    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @ApiModelProperty("面试评级")
    private Integer rate;

    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

    @ApiModelProperty("面试状态")
    private Integer status;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("简历id")
    private Long resumeId;

}
