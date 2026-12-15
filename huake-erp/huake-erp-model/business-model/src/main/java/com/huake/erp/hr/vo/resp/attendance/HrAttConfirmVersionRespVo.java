package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤确认发送版本历史。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("考勤确认发送版本历史")
public class HrAttConfirmVersionRespVo {
    @ApiModelProperty("发送快照ID")
    private Long snapshotId;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @ApiModelProperty("发送次数，不包含0号底稿")
    private Integer sendTimes;
    @ApiModelProperty(value = "发送版本号，按该人员的发送次数生成", example = "v1")
    private String versionNo;
    @ApiModelProperty("版本说明，按当前语言描述首次发送、重新发送或撤回原因；历史原因未留存时仅描述已撤回")
    private String versionDescription;
    @ApiModelProperty("是否当前发送版本")
    private Boolean currentVersion;
    @ApiModelProperty("发送状态：2已发送 3已撤回")
    private Integer sendStatus;
    @ApiModelProperty("本版本确认状态：1未确认 2已确认")
    private Integer confirmStatus;
    @ApiModelProperty("本版本确认方式：1员工点击 2系统自动；未确认为空")
    private Integer confirmType;
    @ApiModelProperty("本版本发送快照生成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;
    @ApiModelProperty("本版本实际确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date confirmTime;
    @ApiModelProperty("本版本凭证ID；未确认时为空")
    private Long certId;
    @ApiModelProperty("凭证状态：1有效 2已失效；未确认时为空")
    private Integer certStatus;
    @ApiModelProperty("当前版本是否处于自动撤回处理中或失败，凭证需暂停使用")
    private Boolean autoWithdrawLocked;
    @ApiModelProperty("撤回类型：1管理员手工 2系统自动；历史缺少记录时为空")
    private Integer withdrawType;
    @ApiModelProperty("可追溯的撤回原因；历史未确认手工撤回未留存时为空")
    private String withdrawReason;
    @ApiModelProperty("可追溯的撤回时间；无证据时为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date withdrawTime;
}

