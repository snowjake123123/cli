package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-项目方案规则/模板匹配结果
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectMatchRespVo", description = "工作报告中心-项目方案规则/模板匹配结果")
public class CoWrProjectMatchRespVo implements Serializable {

    @ApiModelProperty("命中规则ID")
    private Long ruleId;

    @ApiModelProperty("命中规则名称")
    private String ruleName;

    @ApiModelProperty("命中规则版本")
    private Integer ruleVersion;

    @ApiModelProperty("审批流程模型ID")
    private Long flowModelId;

    @ApiModelProperty("审批流程名称")
    private String flowModelName;

    @ApiModelProperty("提交方式 1在线填写 2文件上传，可多选")
    private List<Integer> submitModes;

    @ApiModelProperty("允许主文件格式")
    private List<String> allowFileTypes;

    @ApiModelProperty("主文件上限(MB)")
    private Integer primaryFileMaxMb;

    @ApiModelProperty("单个附件上限(MB)")
    private Integer attachMaxMb;

    @ApiModelProperty("命中模板列表（仅启用且已发布）")
    private List<CoWrProjectTemplateRespVo> templateList;
}
