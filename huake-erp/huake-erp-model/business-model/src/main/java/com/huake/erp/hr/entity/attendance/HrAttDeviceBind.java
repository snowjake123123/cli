package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤设备绑定（防作弊）。
 *
 * <p>业务主体锚点为组织用户 user_id（员工档案只作人事属性来源，可能为空）。
 * 首次成功打卡自动建立绑定；离职生效或用户禁用时全部有效绑定置为已失效(2)；
 * 管理员解绑置为已解绑(3)，解绑后下次打卡将重新绑定。
 * deviceSummary 为前端上报的设备型号（如 iPhone 17 Pro），仅用于列表展示；
 * deviceId 为敏感设备标识，原样存储供匹配，不外露、不进操作日志。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("hr_att_device_bind")
@ApiModel("行政考勤设备绑定")
public class HrAttDeviceBind implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 业务字段（deviceSummary 参与操作日志 diff，deviceId 敏感不参与） ----------

    @FieldName("设备名称摘要")
    @ApiModelProperty("设备名称摘要（前端上报的设备型号）")
    private String deviceSummary;

    @TableField(exist = false)
    @FieldName("员工")
    private String employeeName;

    // ---------- 不参与日志的敏感与关联字段 ----------

    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;

    @ApiModelProperty("员工档案ID（可能为空，离职判定：禁用用户 OR 关联员工档案状态）")
    private Long employeeId;

    @ApiModelProperty("设备唯一标识（敏感字段，不外露、不进操作日志）")
    private String deviceId;

    @ApiModelProperty("首次绑定时间")
    private Date bindTime;

    @ApiModelProperty("最近打卡时间")
    private Date lastPunchTime;

    /**
     * 绑定状态：1有效、2因离职或用户禁用失效、3管理员或轮换解绑。
     */
    @ApiModelProperty("绑定状态：1有效 2已失效（离职或用户禁用） 3已解绑")
    private Integer status;

    @ApiModelProperty("当前设备自动打卡开关：0关闭 1开启")
    private Integer autoPunchFlag;

    @ApiModelProperty("解绑时间")
    private Date unbindTime;

    @ApiModelProperty("解绑操作人ID")
    private Long unbindBy;

    @ApiModelProperty("解绑原因")
    private String unbindReason;

    // ---------- 审计与隔离 ----------

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @ApiModelProperty("修改时间")
    private Date updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
