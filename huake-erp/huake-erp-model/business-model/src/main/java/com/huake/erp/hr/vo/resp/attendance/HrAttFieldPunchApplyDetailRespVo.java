package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@ApiModel("外勤打卡审批详情")
public class HrAttFieldPunchApplyDetailRespVo {

    @ApiModelProperty("外勤审批单ID，与打卡事实ID相同")
    private Long punchEventId;

    @ApiModelProperty("外勤单号，历史未编号时为空")
    private String billCode;

    @ApiModelProperty("审批状态：0审批中 1通过 2驳回 3异常关闭 5取消 7退回")
    private Integer approvalStatus;

    @ApiModelProperty("协同流程实例ID")
    private Long instanceId;

    @ApiModelProperty("考勤业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    @ApiModelProperty("实际打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date eventTime;

    @ApiModelProperty("提交时的应打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date scheduledTime;

    @ApiModelProperty("打卡方向：1上班 2下班")
    private Integer eventType;

    @ApiModelProperty("打卡地点名称")
    private String locationName;

    @ApiModelProperty("员工档案ID，可能为空")
    private Long employeeId;

    @ApiModelProperty("员工工号快照")
    private String employeeNo;

    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("外勤打卡备注")
    private String remark;

    @ApiModelProperty("外勤打卡照片附件")
    private List<BizFileResp> files;
}
