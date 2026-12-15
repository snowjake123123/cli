package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-规则冲突检测返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleConflictRespVo", description = "工作报告中心-规则冲突检测返回数据")
public class CoWrRuleConflictRespVo implements Serializable {

    @ApiModelProperty("是否存在冲突")
    private Boolean conflict;

    @ApiModelProperty("冲突提示文案")
    private String message;
}
