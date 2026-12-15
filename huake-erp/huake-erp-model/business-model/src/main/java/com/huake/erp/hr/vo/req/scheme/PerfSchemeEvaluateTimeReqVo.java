package com.huake.erp.hr.vo.req.scheme;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 绩效方案评估日期计算请求。
 *
 * @author heyangyang
 * @since 2026-12-01
 */
@Getter
@Setter
@ApiModel("绩效方案评估日期计算请求")
public class PerfSchemeEvaluateTimeReqVo extends KeywordVo {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("编辑时传入的方案ID，新增或复制时留空")
    private Long schemeId;

    @NotNull(message = "{NotNull.PerfSchemeBaseVo.cycleType}")
    @ApiModelProperty("考核周期类型：0 月度，1 至 4 季度，5 年度")
    private Integer cycleType;

    @NotBlank(message = "{NotNull.PerfSchemeBaseVo.cycleTime}")
    @ApiModelProperty("考核周期日期，格式 yyyy-MM-dd，季度和年度传所选年份的 1 月 1 日")
    private String cycleTime;
}
