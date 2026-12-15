package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 基础设置总览响应（配置指引 + 风险提示，一次请求返回两块）。
 *
 * <p>step/type 均为数字编码，前端自行映射跳转链接。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("基础设置总览响应")
public class HrAttOverviewRespVo {

    @ApiModelProperty("配置指引（7 步固定顺序）")
    private List<HrAttOverviewGuideStepVo> guideSteps;

    @ApiModelProperty("风险提示（仅返回触发的风险）")
    private List<HrAttOverviewRiskVo> risks;
}
