package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效设置-评分设置
 *
 * @author heyangyang
 * @since 2024-08-05
 */
@Setter
@Getter
public class PerfScoreSettingVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评分人以及占比设置")
    @Size(min = 1, message = "{Size.PerfScoreSettingVo.scoreList}")
    @NotNull(message = "{NotNull.PerfScoreSettingVo.scoreList}")
    private List<PerfScoreVo> scoreList;

    @ApiModelProperty("评分设置其他设置")
    @NotNull(message = "{NotNull.PerfScoreSettingVo.scoreInfo}")
    @Valid
    private PerfScoreInfoVo scoreInfo;

    @ApiModelProperty(value = "特权设置")
    @NotNull(message = "{NotNull.PerfScoreSettingVo.privilegeSetting}")
    @Valid
    private PerfRulePrivilegeVo privilegeSetting;
}
