package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Set;

/**
 * 创建考勤确认单请求。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("创建考勤确认单请求")
public class HrAttConfirmCreateReqVo extends PermissionParamVo {
    @Size(max = 50, message = "{Size.HrAttConfirmCreateReqVo.confirmName}")
    @NotBlank(message = "{NotBlank.HrAttConfirmCreateReqVo.confirmName}")
    @ApiModelProperty(value = "确认单名称", required = true)
    private String confirmName;

    @NotBlank(message = "{NotBlank.HrAttConfirmCreateReqVo.statMonth}")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "{Pattern.HrAttConfirmCreateReqVo.statMonth}")
    @ApiModelProperty(value = "考勤月份", required = true)
    private String statMonth;

    @ApiModelProperty("是否包含月份内离职人员")
    private Integer includeResignFlag = 0;

    @Valid
    @NotEmpty(message = "{NotEmpty.HrAttConfirmCreateReqVo.confirmScope}")
    @ApiModelProperty(value = "确认人员范围：对象类型1部门、2人员；人员对象ID为员工档案ID", required = true)
    private List<HrAttGroupScopeItemReqVo> confirmScope;

    @ApiModelProperty(value = "服务端展开后的部门ID", hidden = true)
    private List<Long> selectedDeptIds;

    @ApiModelProperty(value = "服务端提取的员工档案ID", hidden = true)
    private List<Long> selectedEmployeeIds;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long operatorId;

    @ApiModelProperty(value = "是否可查看全部员工档案", hidden = true)
    private Boolean hasAllPermission;

    @ApiModelProperty(value = "授权部门ID", hidden = true)
    private Set<Long> permissionDeptIds;

    @ApiModelProperty(value = "授权员工档案ID", hidden = true)
    private Set<Long> permissionEmployeeIds;

    @ApiModelProperty(value = "最终提交幂等键", hidden = true)
    private String createRequestId;

    @ApiModelProperty(value = "已校验的底稿修订令牌", hidden = true)
    private String revisionToken;

    @ApiModelProperty(value = "预览数据版本", hidden = true)
    private String dataVersion;

    @ApiModelProperty(value = "调取本人签名", hidden = true)
    private Integer signatureFlag;

    @ApiModelProperty(value = "自动确认", hidden = true)
    private Integer autoConfirmFlag;

    @ApiModelProperty(value = "自动确认相对发送日的天数", hidden = true)
    private Integer autoConfirmDays;
    @ApiModelProperty(value = "自动确认当天时刻，HH:mm:ss", hidden = true)
    private String autoConfirmTime;

    @ApiModelProperty(value = "创建日程", hidden = true)
    private Integer scheduleFlag;

    @ApiModelProperty(value = "日程相对发送日的天数", hidden = true)
    private Integer scheduleDays;
    @ApiModelProperty(value = "日程当天时刻，HH:mm:ss", hidden = true)
    private String scheduleTimeOfDay;
    @ApiModelProperty(value = "日程提前提醒小时数", hidden = true)
    private Integer scheduleRemindHours;
}
