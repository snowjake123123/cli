package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 工作报告中心-项目方案主表
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@TableName("co_wr_project")
@ApiModel(value = "CoWrProject对象", description = "工作报告中心-项目方案主表")
@Setter
@Getter
public class CoWrProject extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 项目方案ID
     */
    @TableId(value = "project_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("项目方案ID")
    private Long projectId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 方案编号（FA-YYMMDD-NNN）
     */
    @ApiModelProperty("方案编号")
    private String code;

    /**
     * 项目方案名称（≤100）
     */
    @ApiModelProperty("项目方案名称")
    private String title;

    /**
     * 汇报人ID
     */
    @ApiModelProperty("汇报人ID")
    private Long reporterId;

    /**
     * 汇报人姓名
     */
    @ApiModelProperty("汇报人姓名")
    private String reporterName;

    /**
     * 汇报部门ID
     */
    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    /**
     * 汇报部门名称
     */
    @ApiModelProperty("汇报部门名称")
    private String deptName;

    /**
     * 项目分类：1流程优化 2产品规划 3经营改善 4其他方案
     */
    @ApiModelProperty("项目分类 1流程优化 2产品规划 3经营改善 4其他方案")
    private Integer category;

    /**
     * 项目负责人ID
     */
    @ApiModelProperty("项目负责人ID")
    private Long ownerId;

    /**
     * 项目负责人姓名
     */
    @ApiModelProperty("项目负责人姓名")
    private String ownerName;

    /**
     * 计划开始日期
     */
    @ApiModelProperty("计划开始日期")
    private Date planStartDate;

    /**
     * 计划结束日期
     */
    @ApiModelProperty("计划结束日期")
    private Date planEndDate;

    /**
     * 实际开始日期（系统按实施状态记录）
     */
    @ApiModelProperty("实际开始日期")
    private Date actualStartDate;

    /**
     * 实际结束日期（系统按实施状态记录）
     */
    @ApiModelProperty("实际结束日期")
    private Date actualEndDate;

    /**
     * 提交方式：1在线填写 2文件上传
     */
    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    /**
     * 项目方案模板ID
     */
    @ApiModelProperty("项目方案模板ID")
    private Long templateId;

    /**
     * 项目方案模板版本
     */
    @ApiModelProperty("项目方案模板版本")
    private Integer templateVersion;

    /**
     * 命中规则ID（提交时快照）
     */
    @ApiModelProperty("命中规则ID")
    private Long ruleId;

    /**
     * 命中规则版本
     */
    @ApiModelProperty("命中规则版本")
    private Integer ruleVersion;

    /**
     * 审批流程模型ID（命中规则绑定，提交时冻结）
     */
    @ApiModelProperty("审批流程模型ID")
    private Long flowModelId;

    /**
     * 审批流程名称
     */
    @ApiModelProperty("审批流程名称")
    private String flowModelName;

    /**
     * 审批状态：1草稿 2审批中 3审批通过 4审批驳回
     */
    @ApiModelProperty("审批状态 1草稿 2审批中 3审批通过 4审批驳回")
    private Integer approvalStatus;

    /**
     * 实施状态：1未开始 2进行中 3已完成 4已终止
     */
    @ApiModelProperty("实施状态 1未开始 2进行中 3已完成 4已终止")
    private Integer implStatus;

    /**
     * 方案内容字段值JSON（固定字段 + 模板字段）
     */
    @ApiModelProperty("方案内容字段值JSON")
    private String contentJson;

    /**
     * 主文件ID（文件上传方式）
     */
    @ApiModelProperty("主文件ID")
    private Long primaryFileId;

    /**
     * 附加附件ID逗号串
     */
    @ApiModelProperty("附加附件ID逗号串")
    private String attachFileIds;

    /**
     * 提交审批时间
     */
    @ApiModelProperty("提交审批时间")
    private Date submitTime;

    /**
     * 审批完成时间
     */
    @ApiModelProperty("审批完成时间")
    private Date approvalTime;

    /**
     * 实施状态更新时间
     */
    @ApiModelProperty("实施状态更新时间")
    private Date implUpdateTime;

    /**
     * 实施状态更新原因
     */
    @ApiModelProperty("实施状态更新原因")
    private String implReason;

    /**
     * 乐观锁版本
     */
    @Version
    @ApiModelProperty("乐观锁版本")
    private Integer version;
}
