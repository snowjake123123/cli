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
 * 工作报告中心-模板分页返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplatePageRespVo", description = "工作报告中心-模板分页返回数据")
public class CoWrTemplatePageRespVo implements Serializable {

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String templateName;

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

    @ApiModelProperty("字段数量")
    private Integer fieldCount;

    @ApiModelProperty("必填字段数量")
    private Integer requiredCount;

    @ApiModelProperty("必填字段名称（顿号拼接）")
    private String requiredNames;

    @ApiModelProperty("状态 0停用 1启用")
    private Integer status;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("当前发布版本号")
    private Integer currentVersion;
}
