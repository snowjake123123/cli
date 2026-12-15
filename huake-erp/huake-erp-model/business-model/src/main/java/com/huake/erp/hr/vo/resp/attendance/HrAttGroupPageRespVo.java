package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 考勤组分页查询响应（仅列表页展示、筛选回显与行操作所需字段）。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组分页查询响应")
public class HrAttGroupPageRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤组名称")
    private String groupName;

    @ApiModelProperty("考勤类型：1固定班制 2排班制 3自由班制")
    private Integer attType;

    @ApiModelProperty("负责人用户ID")
    private Long leaderUserId;

    /**
     * 按负责人用户ID关联查询的当前姓名。
     */
    @ApiModelProperty("负责人当前姓名")
    private String leaderName;

    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @ApiModelProperty("需要打卡人数（在职员工，去重计数）")
    private Long needPunchCount;

    @ApiModelProperty("无需打卡人数（在职员工，去重计数）")
    private Long noPunchCount;

    @ApiModelProperty("工作日/班次摘要：按每天关联的班次分组、组内周几压缩（连续≥3天用「至」，1~2天用「、」）、"
            + "组间按组内最小星期升序；多行由前端逐行渲染。"
            + "如 [\"周一至周五｜标准班 09:00-18:00\",\"周六、周日｜休息\"]")
    private List<String> workdayShifts;

    @ApiModelProperty("GPS打卡开关：0关闭 1开启")
    private Integer gpsPunchFlag;

    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启")
    private Integer wifiPunchFlag;

    @ApiModelProperty("考勤方式：1地点 2Wi-Fi 3地点+Wi-Fi 0未配置")
    private Integer punchMode;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("更新人姓名")
    private String updateName;
    /**
     * 本次管理视图的不可变组版本，不作为稳定主档ID。
     */
    @ApiModelProperty("管理视图组版本ID")
    private Long groupVersionId;

    /**
     * 组内内容修订号。
     */
    @ApiModelProperty("组内容版本号")
    private Long groupVersionNo;

    /**
     * 管理视图的生效日期，可能是次日，不代表今天运行版本。
     */
    @ApiModelProperty("本配置生效业务日期")
    private LocalDate effectiveBusinessDate;

    /**
     * 稳定主档保存CAS，编辑时回传。
     */
    @ApiModelProperty("主档保存CAS")
    private Integer versionNo;
}
