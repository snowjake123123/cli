package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.co.vo.req.report.CoWrRuleCcVo;
import com.huake.erp.co.vo.req.report.CoWrRuleChainVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-报告命中规则返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordMatchRuleRespVo", description = "工作报告中心-报告命中规则返回数据")
public class CoWrRecordMatchRuleRespVo implements Serializable {

    @ApiModelProperty("是否命中规则")
    private Boolean matched;

    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("规则版本")
    private Integer ruleVersion;

    @ApiModelProperty("提交截止时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deadline;

    @ApiModelProperty("提交方式集合 1在线填写 2文件上传")
    private List<Integer> submitModes;

    @ApiModelProperty("允许主文件格式集合")
    private List<String> allowFileTypes;

    @ApiModelProperty("主文件大小上限(MB)")
    private Integer primaryFileMaxMb;

    @ApiModelProperty("附加附件单文件上限(MB)")
    private Integer attachMaxMb;

    @ApiModelProperty("自动归档天数")
    private Integer autoArchiveDays;

    @ApiModelProperty("报告模板ID")
    private Long templateId;

    @ApiModelProperty("报告模板名称")
    private String templateName;

    @ApiModelProperty("当前汇报人可选的适用模板列表")
    private List<CoWrTemplateOptionRespVo> templateList;

    @ApiModelProperty("汇报链明细")
    private List<CoWrRuleChainVo> chainList;

    @ApiModelProperty("抄送人明细")
    private List<CoWrRuleCcVo> ccList;

    @ApiModelProperty("汇报链是否可解析")
    private Boolean chainResolvable;
}
