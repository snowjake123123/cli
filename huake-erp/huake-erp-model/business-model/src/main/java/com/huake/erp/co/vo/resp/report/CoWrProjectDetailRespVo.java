package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-项目方案详情
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectDetailRespVo", description = "工作报告中心-项目方案详情")
public class CoWrProjectDetailRespVo implements Serializable {

    @ApiModelProperty("项目方案ID")
    private Long projectId;

    @ApiModelProperty("方案编号")
    private String code;

    @ApiModelProperty("项目方案名称")
    private String title;

    @ApiModelProperty("汇报人ID")
    private Long reporterId;

    @ApiModelProperty("汇报人姓名")
    private String reporterName;

    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    @ApiModelProperty("汇报部门名称")
    private String deptName;

    @ApiModelProperty("项目分类 1流程优化 2产品规划 3经营改善 4其他方案")
    private Integer category;

    @ApiModelProperty("项目分类名称")
    private String categoryName;

    @ApiModelProperty("项目负责人ID")
    private Long ownerId;

    @ApiModelProperty("项目负责人姓名")
    private String ownerName;

    @ApiModelProperty("参与人列表")
    private List<CoWrRuleMemberRespVo> participantList;

    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @ApiModelProperty("实际开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @ApiModelProperty("实际结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("提交方式名称")
    private String submitModeName;

    @ApiModelProperty("项目方案模板ID")
    private Long templateId;

    @ApiModelProperty("项目方案模板名称")
    private String templateName;

    @ApiModelProperty("项目方案模板版本")
    private Integer templateVersion;

    @ApiModelProperty("模板字段列表（按模板版本）")
    private List<CoWrTemplateFieldRespVo> fieldList;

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

    @ApiModelProperty("审批状态 1草稿 2审批中 3审批通过 4审批驳回")
    private Integer approvalStatus;

    @ApiModelProperty("审批状态名称")
    private String approvalStatusName;

    @ApiModelProperty("实施状态 1未开始 2进行中 3已完成 4已终止")
    private Integer implStatus;

    @ApiModelProperty("实施状态名称")
    private String implStatusName;

    @ApiModelProperty("方案内容字段值JSON")
    private String contentJson;

    @ApiModelProperty("主文件ID")
    private Long primaryFileId;

    @ApiModelProperty("主文件列表")
    private List<SysFile> mainFiles;

    @ApiModelProperty("附加附件列表")
    private List<SysFile> attachFiles;

    @ApiModelProperty("提交审批时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    @ApiModelProperty("审批完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approvalTime;

    @ApiModelProperty("实施状态更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date implUpdateTime;

    @ApiModelProperty("实施状态更新原因")
    private String implReason;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("是否可编辑")
    private Boolean canEdit;

    @ApiModelProperty("是否可提交审批")
    private Boolean canSubmit;

    @ApiModelProperty("是否可撤回")
    private Boolean canWithdraw;

    @ApiModelProperty("是否可删除")
    private Boolean canDelete;

    @ApiModelProperty("是否可更新实施状态")
    private Boolean canUpdateImpl;
}
