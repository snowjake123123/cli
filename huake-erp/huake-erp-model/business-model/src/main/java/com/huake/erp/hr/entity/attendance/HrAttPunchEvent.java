package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.hr.typehandler.HrAttLocalDateTimeTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 员工实际打卡事实。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_punch_event", autoResultMap = true)
@ApiModel("员工实际打卡事实")
public class HrAttPunchEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工工号快照")
    private String employeeNo;

    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    @ApiModelProperty("部门ID快照")
    private Long deptId;

    @ApiModelProperty("部门名称快照")
    private String deptName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("考勤日期")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date attendanceDate;

    @ApiModelProperty("事件类型：1上班 2下班 3补卡")
    private Integer eventType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("事件时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date eventTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交目标计划时间快照")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date targetScheduledTime;

    @ApiModelProperty("提交目标节点场景：1正常班次 2加班")
    private Integer targetNodeScene;

    /**
     * 补卡和无应打时间的加班卡绑定的原节点 ID。
     */
    private Long targetNodeId;

    /**
     * 补卡目标方向，1 上班、2 下班。
     */
    private Integer targetNodeDirection;

    /**
     * 产生本条补卡事实的申请 ID，用于幂等落账及撤销。
     */
    private Long patchApplyId;


    @ApiModelProperty("是否有效：1有效 2无效")
    private Integer validStatus;

    @ApiModelProperty("无效原因类型")
    private Integer invalidReasonType;

    /**
     * 实际命中的位置校验方式：1定位、2Wi-Fi；外勤或外部未知时为空。
     */
    @ApiModelProperty("实际打卡方式：1定位 2Wi-Fi，外勤或外部未知为空")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer method;

    @ApiModelProperty("打卡触发方式：1手动 2自动")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer triggerType;

    /**
     * 本条事实是否由更新打卡产生，不表示节点当前能否更新；历史未记录时为空。
     */
    @ApiModelProperty("是否由更新打卡产生：0否 1是，历史未知为空")
    private Integer updatedFlag;

    @ApiModelProperty("是否外勤打卡：0否 1是")
    private Integer fieldFlag;

    @ApiModelProperty("是否参与节点结果计算：0否 1是")
    private Integer countResultFlag;

    @ApiModelProperty("设备标识")
    private String deviceId;

    @ApiModelProperty("位置名称快照")
    private String locationName;

    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @ApiModelProperty("纬度")
    private BigDecimal latitude;

    @ApiModelProperty("定位精度，单位米")
    private BigDecimal locationAccuracy;

    @ApiModelProperty("打卡Wi-Fi BSSID快照")
    private String wifiBssid;

    /**
     * 打卡时设备上报的Wi-Fi名称快照；未提供及未保存该字段的历史事实为空。
     */
    @ApiModelProperty("打卡Wi-Fi名称SSID快照，未提供时为空")
    private String wifiSsid;

    @ApiModelProperty("打卡归属考勤组ID")
    private Long groupId;

    @ApiModelProperty("数据来源：1原生 2钉钉 3久火模板 4管理员")
    private Integer source;

    @ApiModelProperty("外部导入批次ID")
    private Long sourceBatchId;

    @ApiModelProperty("打卡备注")
    private String remark;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
}
