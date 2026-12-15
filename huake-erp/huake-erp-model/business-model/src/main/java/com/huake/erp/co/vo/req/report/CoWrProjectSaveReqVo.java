package com.huake.erp.co.vo.req.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-项目方案保存参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectSaveReqVo", description = "工作报告中心-项目方案保存参数")
public class CoWrProjectSaveReqVo implements Serializable {

    @ApiModelProperty("项目方案ID（编辑时必填）")
    private Long projectId;

    @ApiModelProperty("项目方案名称（≤100）")
    private String title;

    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    @ApiModelProperty("汇报部门名称")
    private String deptName;

    @ApiModelProperty("项目分类 1流程优化 2产品规划 3经营改善 4其他方案")
    private Integer category;

    @ApiModelProperty("项目负责人ID")
    private Long ownerId;

    @ApiModelProperty("项目负责人姓名")
    private String ownerName;

    @ApiModelProperty("参与人ID集合")
    private List<Long> participantIds;

    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("项目方案模板ID")
    private Long templateId;

    @ApiModelProperty("方案内容字段值JSON")
    private String contentJson;

    @ApiModelProperty("主文件ID（文件上传方式）")
    private Long primaryFileId;

    @ApiModelProperty("附加附件ID集合")
    private List<Long> attachFileIds;
}
