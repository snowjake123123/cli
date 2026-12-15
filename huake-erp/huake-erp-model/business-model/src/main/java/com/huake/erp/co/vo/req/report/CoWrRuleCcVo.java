package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-规则抄送人明细参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRuleCcVo", description = "工作报告中心-规则抄送人明细参数")
public class CoWrRuleCcVo implements Serializable {

    @ApiModelProperty("抄送人ID")
    private Long targetId;

    @ApiModelProperty("抄送人姓名")
    private String targetName;
}
