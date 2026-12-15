package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.resp.HrGradeApplicationStandardVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 职级申请保存请求
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationSaveVo", description = "职级申请保存请求")
public class HrGradeApplicationSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请ID（有值为编辑，无值为新增）")
    private Long id;

    @ApiModelProperty("职级档案ID")
    private Long archiveId;

    @ApiModelProperty("申请编号")
    @Size(max = 64, message = "{Size.HrGradeApplicationSaveVo.applicationCode}")
    private String applicationCode;

    @ApiModelProperty("申请人")
    @NotNull(message = "{NotNull.HrGradeApplicationSaveVo.employeeId}")
    private Long employeeId;

    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("当前职级档案中的id")
    private Long currentArchiveLevelId;

    @ApiModelProperty("当前职级")
    @NotNull(message = "{NotNull.HrGradeApplicationSaveVo.currentLevelId}")
    private Long currentLevelId;

    @ApiModelProperty("目标职级")
    @NotNull(message = "{NotNull.HrGradeApplicationSaveVo.targetLevelId}")
    private Long targetLevelId;

    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    @NotNull(message = "{NotNull.HrGradeApplicationSaveVo.evaluationCycle}")
    private Integer evaluationCycle;

    @ApiModelProperty("窗口期天数（null表示无窗口期选项，仅年度/半年/季度时有效）")
    private Integer windowDays;

    @ApiModelProperty("职级调整要求：1-有窗口期且要求调整，2-仅要求调整，null-不要求调整")
    private Integer requireAdjust;

    @ApiModelProperty("申请原因")
    @Size(max = 500, message = "{Size.HrGradeApplicationSaveVo.applicationReason}")
    private String applicationReason;

    @ApiModelProperty("审批状态：0-审批中，1-审核通过，2-审核驳回，3-异常关闭，4-未提交，5-已取消，6-空，7-审批拒绝")
    private Integer flowStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("关键维度列表（source区分来源：1-通用标准，2-岗位标准）")
    private List<HrGradeApplicationStandardVo> dimensions;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;
}
