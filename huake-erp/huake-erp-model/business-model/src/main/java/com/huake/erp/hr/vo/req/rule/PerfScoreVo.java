package com.huake.erp.hr.vo.req.rule;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Min;
import java.io.Serial;
import java.io.Serializable;

/**
 * 绩效设置-评分设置
 *
 * @author heyangyang
 * @since 2024-08-05
 */
@Setter
@Getter
public class PerfScoreVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评分类型 0 自评 1 一级评分 2 二级评分")
    private Integer scoringType;

    @ApiModelProperty("人员类型 0: 二级主管 1 直属主管 2 分属主管 3 自定义")
    private Integer personnelType;

    @ApiModelProperty("自定义人员ID")
    private Long userId;

    @ApiModelProperty("自定义人员名称")
    private String userName;

    @ApiModelProperty("评分占比")
    @Min(value = NumberConstants.ONE, message = "{Min.PerfScoreVo.scoreRatio}")
    private Integer scoreRatio = NumberConstants.ZERO;

    @ApiModelProperty("评分期限")
    private Integer scoreDeadline;

    @ApiModelProperty("允许查看他人评分")
    private Boolean allowViewScore;

    @ApiModelProperty("允许增减分项")
    private Boolean allowIncreaseDecreasePoints;
}
