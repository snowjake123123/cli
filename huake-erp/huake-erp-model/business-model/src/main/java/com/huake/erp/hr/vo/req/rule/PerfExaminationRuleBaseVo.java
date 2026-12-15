package com.huake.erp.hr.vo.req.rule;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 绩效设置基础设置
 *
 * @author heyangyang
 * @since 2024-12-17
 */
@Getter
@Setter
@ToString
public class PerfExaminationRuleBaseVo implements Serializable {

    /**
     * 是否5分制
     */
    @ApiModelProperty(value = "是否5分制")
    @TableField("is_five_score")
    private Boolean isFiveScore;

    @ApiModelProperty(value = "分制设置")
    @NotNull(message = "{NotNull.PerfExaminationRuleBaseVo.scoreSetting}")
    @Max(value = 100, message = "{Max.PerfExaminationRuleBaseVo.scoreSetting}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal scoreSetting;

}
