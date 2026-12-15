package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤疑似作弊记录。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName("hr_att_cheat_record")
@ApiModel("行政考勤疑似作弊记录")
public class HrAttCheatRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    @ApiModelProperty("业务日期")
    private Date attendanceDate;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("关联打卡事件ID")
    private Long punchEventId;

    @ApiModelProperty("关联打卡节点ID")
    private Long nodeId;

    @ApiModelProperty("命中类型位掩码：1他人代打卡 2更换手机打卡 3两者")
    private Integer cheatType;

    @ApiModelProperty("设备标识")
    private String deviceId;

    @ApiModelProperty("设备摘要")
    private String deviceSummary;

    @ApiModelProperty("处理结果说明")
    private String resultNote;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
