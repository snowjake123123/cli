package com.huake.erp.co.vo.req.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-项目方案分页查询参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoWrProjectPageReqVo", description = "工作报告中心-项目方案分页查询参数")
public class CoWrProjectPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("数据范围 MY我的项目 TEAM团队项目")
    private String scope;

    @ApiModelProperty("审批状态 1草稿 2审批中 3审批通过 4审批驳回")
    private List<Integer> approvalStatuses;

    @ApiModelProperty("实施状态 1未开始 2进行中 3已完成 4已终止")
    private List<Integer> implStatuses;

    @ApiModelProperty("项目分类 1流程优化 2产品规划 3经营改善 4其他方案")
    private Integer category;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("关键词（名称/汇报人/负责人/参与人）")
    private String keyword;

    @ApiModelProperty("日期维度 PLAN_START计划开始 PLAN_END计划结束 ACTUAL_START实际开始 ACTUAL_END实际结束")
    private String dateMode;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("排序字段 updateTime/planStartDate/planEndDate/actualStartDate/actualEndDate")
    private String sortBy;

    @ApiModelProperty("排序方式 asc/desc")
    private String sortType;

    @ApiModelProperty("汇报人ID集合")
    private List<Long> reporterIds;

    @ApiModelProperty("部门ID集合")
    private List<Long> deptIds;

    @ApiModelProperty("项目负责人ID集合")
    private List<Long> ownerIds;

    @ApiModelProperty("参与人ID集合")
    private List<Long> participantIds;

    @ApiModelProperty("漏斗字段类型 reporter汇报人 dept汇报部门 owner项目负责人 participant参与人")
    private String funnelFieldType;

    @ApiModelProperty(value = "角色数据权限用户ID集合", hidden = true)
    private List<Long> authUserIds;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty("导出勾选的项目方案ID集合（为空则按筛选条件导出）")
    private List<Long> projectIds;
}
