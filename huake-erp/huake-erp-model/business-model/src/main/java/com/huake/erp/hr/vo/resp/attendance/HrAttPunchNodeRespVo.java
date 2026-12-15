package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * APP 当日打卡节点响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP当日打卡节点响应")
public class HrAttPunchNodeRespVo {

    @ApiModelProperty("节点ID，来自current接口返回；节点被重算后ID会变化，提交前若收到72869请重新调用current并让员工确认")
    private Long nodeId;

    @ApiModelProperty("业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    @ApiModelProperty("节点序号")
    private Integer seqNo;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @ApiModelProperty("节点场景：1正常班次 2加班")
    private Integer nodeScene;

    @ApiModelProperty("节点名称")
    private String nodeName;

    @ApiModelProperty("计划时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date scheduledTime;

    @ApiModelProperty("已计入考勤的实际打卡时间；首页有待审批外勤时优先展示pendingFieldTime")
    @JsonFormat(pattern = "HH:mm:ss", timezone = "GMT+8")
    private Date actualTime;

    @ApiModelProperty("窗口开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowStart;

    @ApiModelProperty("窗口结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date windowEnd;

    @ApiModelProperty("计划日期（日历日）。跨日班次用于区分昨天/今天，如attendanceDate=10-08 的下班节点 scheduledTime=06:00 实际落在 10-09")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date scheduledDate;

    @ApiModelProperty("实际打卡日期（日历日）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualDate;

    /**
     * 应打卡节点的考勤判定，未判定或豁免时为空。
     */
    @ApiModelProperty("节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡")
    private Integer nodeResult;

    /**
     * 节点打卡窗口及完成状态，操作资格需同时检查免卡标记。
     */
    @ApiModelProperty("节点状态：1未开放 2窗口开放 3已打卡（含待审批外勤） 4已关闭，打卡操作需同时判断exemptFlag")
    private Integer nodeStatus;

    /**
     * 是否豁免打卡，1表示无需打卡。
     */
    @ApiModelProperty("是否豁免打卡：0否 1是")
    private Integer exemptFlag;

    /**
     * 节点豁免原因编码，按原节点返回。
     */
    @ApiModelProperty("豁免类型：1请假覆盖 2外出覆盖 3出差覆盖 4异动豁免 5无需打卡日")
    private Integer exemptType;

    @ApiModelProperty("证据类型：1管理员调整 2有效补卡 3有效原始打卡与申请覆盖 4缺卡推导")
    private Integer evidenceType;

    @ApiModelProperty("证据记录ID，可回溯补卡单或管理员调整记录")
    private Long evidenceId;

    @ApiModelProperty("有效打卡事实ID")
    private Long eventId;

    @ApiModelProperty("打卡方式：1定位 2Wi-Fi（已打卡节点返回）")
    private Integer punchMethod;

    @ApiModelProperty("打卡触发方式：1手动 2自动（已打卡节点返回）")
    private Integer triggerType;

    @ApiModelProperty("是否外勤打卡：0否 1是，有待审批外勤时展示该次打卡")
    private Integer fieldFlag;

    @ApiModelProperty("打卡地点名称，有待审批外勤时取该次地点")
    private String locationName;

    @ApiModelProperty("所展示打卡事实的Wi-Fi名称SSID，未保存时为空")
    private String wifiSsid;

    @ApiModelProperty("是否允许更新：0否 1是")
    private Integer updateAllowedFlag;

    @ApiModelProperty("待审批的外勤打卡事实ID，无待审批外勤时为空")
    private Long pendingFieldEventId;

    @ApiModelProperty("待审批外勤的提交时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date pendingFieldTime;

    @ApiModelProperty("待审批外勤状态，0审批中，无待审批外勤时为空")
    private Integer pendingFieldApprovalStatus;

    @ApiModelProperty("所展示打卡是否由更新产生：0否 1是，有待审批外勤时取该次打卡的标记")
    private Integer updatedFlag;

    @ApiModelProperty("本节点迟到分钟数")
    private Integer lateMinutes;

    @ApiModelProperty("本节点早退分钟数")
    private Integer earlyMinutes;

    @ApiModelProperty("被更新的失效打卡事实摘要")
    private List<HrAttPunchUpdatedEventVo> updatedEvents;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

}
