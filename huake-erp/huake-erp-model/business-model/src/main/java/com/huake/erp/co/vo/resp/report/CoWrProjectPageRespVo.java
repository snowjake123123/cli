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
 * 工作报告中心-项目方案分页返回数据
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectPageRespVo", description = "工作报告中心-项目方案分页返回数据")
public class CoWrProjectPageRespVo implements Serializable {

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

    @ApiModelProperty("审批状态 1草稿 2审批中 3审批通过 4审批驳回")
    private Integer approvalStatus;

    @ApiModelProperty("审批状态名称")
    private String approvalStatusName;

    @ApiModelProperty("实施状态 1未开始 2进行中 3已完成 4已终止")
    private Integer implStatus;

    @ApiModelProperty("实施状态名称")
    private String implStatusName;

    @ApiModelProperty("项目分类 1流程优化 2产品规划 3经营改善 4其他方案")
    private Integer category;

    @ApiModelProperty("项目分类名称")
    private String categoryName;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("提交方式名称")
    private String submitModeName;

    @ApiModelProperty("项目负责人ID")
    private Long ownerId;

    @ApiModelProperty("项目负责人姓名")
    private String ownerName;

    @ApiModelProperty("参与人姓名（顿号拼接）")
    private String participantNames;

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

    @ApiModelProperty("更新日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
