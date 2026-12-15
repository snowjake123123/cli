package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.EditBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤签到设置（组织级唯一实体，单行就地更新）。
 *
 * <p>与班次/假期/加班一致去版本化：id 即设置行ID，version_no 仅作并发 CAS 防覆盖凭据。
 * 每次保存就地更新，不生成新版本行。
 * 签到设置不进入 hr_att_operation_log（轨迹由审计字段承担）。</p>
 *
 * <p>表无 delete_flag，故自声明全部字段不继承 BaseModel。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@TableName("hr_att_sign_in_setting")
@ApiModel("行政考勤签到设置")
public class HrAttSignInSetting implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 版本化（字段顺序与 §D1 一致）））

    @ApiModelProperty("版本号，并发 CAS 防覆盖凭据（前端回传、保存时递增校验，非业务版本语义）")
    private Integer versionNo;

    // ---------- 业务字段（按 PRD §3.3.1 与 UI 顺序）））

    @ApiModelProperty("签到/签退与拜访地点偏差校验：0关闭 1开启")
    private Integer locationDeviationFlag;

    @ApiModelProperty("拜访地点偏差阈值（米），50～5000")
    private Integer locationDeviationMeters;

    @ApiModelProperty("签到位置与签退位置偏差校验：0关闭 1开启")
    private Integer signDeviationFlag;

    @ApiModelProperty("签到签退位置偏差阈值（米），50～5000")
    private Integer signDeviationMeters;

    @ApiModelProperty("签退时限校验：0关闭 1开启")
    private Integer signOutLimitFlag;

    @ApiModelProperty("签退时限（小时），1～24，从签到成功时刻起计算")
    private Integer signOutLimitHours;

    @ApiModelProperty("外出工作持续时长校验：0关闭 1开启")
    private Integer durationLimitFlag;

    @ApiModelProperty("持续时长阈值（分钟），1～1440，仅有有效签退时判断")
    private Integer durationLimitMinutes;

    @ApiModelProperty("要求选择拜访对象：0关闭 1开启；开启后签到时必填")
    private Integer requireObjectFlag;

    @ApiModelProperty("要求上传图片：0关闭 1开启")
    private Integer requireImageFlag;

    @ApiModelProperty("图片上传方式：1只能拍照 2拍照或相册上传")
    private Integer imageUploadType;

    @ApiModelProperty("图片上传时间：1仅签到 2仅签退 3签到签退都上传")
    private Integer imageUploadTiming;

    @ApiModelProperty("要求填写跟进记录：0关闭 1开启；开启后跟进与签退共同成功或共同失败")
    private Integer requireFollowUpFlag;

    @ApiModelProperty("备注，0~500字")
    private String remark;

    // ---------- 审计字段（规范 §5 顺序：审计 → org → tenant）））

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
