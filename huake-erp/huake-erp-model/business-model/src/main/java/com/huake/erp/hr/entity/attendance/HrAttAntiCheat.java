package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤防作弊配置（组织级唯一，考勤组不可覆盖）。
 *
 * <p>命中疑似作弊只记录、不拦截打卡；保存后对当前组织全部考勤组的新打卡生效。
 * 组织级唯一（uk tenant_id + org_id），首次保存时初始化。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("hr_att_anti_cheat")
@ApiModel("行政考勤防作弊配置")
public class HrAttAntiCheat implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 业务字段（参与操作日志 diff） ----------

    @FieldName("记录疑似作弊打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("记录疑似作弊打卡总开关：0否 1是")
    private Integer enabledFlag;

    @FieldName("他人代打卡判定")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("他人代打卡判定：0否 1是（同一设备滚动24小时内被多名在职员工使用）")
    private Integer proxyPunchFlag;

    @FieldName("更换手机打卡判定")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("更换手机打卡判定：0否 1是（设备不在本人有效绑定列表）")
    private Integer changeDeviceFlag;

    @FieldName("最多可绑定设备数")
    @ApiModelProperty("同一考勤人员最多可绑定设备数，1~10")
    private Integer maxDeviceCount;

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
