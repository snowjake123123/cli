package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 职级评估记录响应
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationRecordRespVo", description = "职级评估记录响应")
public class HrGradeEvaluationRecordRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("评估ID")
    private Long evaluationId;

    @ApiModelProperty("评估人ID")
    private Long evaluatorId;

    @ApiModelProperty("评估人姓名")
    private String evaluatorName;

    @ApiModelProperty("该评委的评估总分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalScore;

    @ApiModelProperty("评估决策：1-建议晋升，2-维持原级，3-建议降级")
    private Integer decision;

    @ApiModelProperty("评估意见")
    private String comment;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("是否可修改记录")
    private Boolean canUpdate;
}
