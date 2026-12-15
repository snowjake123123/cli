package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-规则分页返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRulePageRespVo", description = "工作报告中心-规则分页返回数据")
public class CoWrRulePageRespVo implements Serializable {

    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("报告类型")
    private Integer reportType;

    @ApiModelProperty("报告类型名称")
    private String reportTypeName;

    @ApiModelProperty("适用部门名称（多个逗号分隔）")
    private String deptNames;

    @ApiModelProperty("适用岗位名称（多个逗号分隔）")
    private String postNames;

    @ApiModelProperty("适用角色名称（多个逗号分隔）")
    private String roleNames;

    @ApiModelProperty("适用人员名称（多个逗号分隔）")
    private String userNames;

    @ApiModelProperty("截止时间展示文案")
    private String deadlineShow;

    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("规则版本")
    private Integer ruleVersion;
}
