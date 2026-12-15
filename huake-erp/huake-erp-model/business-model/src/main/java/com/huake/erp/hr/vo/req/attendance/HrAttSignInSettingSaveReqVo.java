package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 行政考勤-签到设置保存请求（PUT /sign-in/setting）。
 *
 * <p>签到设置是组织级唯一实体：DB 无行时 PUT 触发懒初始化首行（默认值即初始设置）；
 * DB 已有行时按 versionNo 做 CAS 就地更新（并发后到者拒绝）。</p>
 *
 * <p>所有 flag 字段二选一 0/1；偏离量/时限字段允许为 null（flag=0 时不要求），
 * 服务端在 service 内按 flag 联动校验必填与范围。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("行政考勤-签到设置保存请求")
public class HrAttSignInSettingSaveReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("当前生效行ID（首次保存由后端生成，修改时必填）")
    private Long id;

    @ApiModelProperty("版本号（打开页面时回显、保存时回传，并发 CAS 防覆盖凭据）")
    private Integer versionNo;

    @Deprecated
    @ApiModelProperty("打开页面时的当前行ID（旧并发凭据，去版本化后由 versionNo 取代；兼容保留）")
    private Long expectedVersionId;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.locationDeviationFlag}")
    @ApiModelProperty("签到/签退与拜访地点偏差校验开关：0关闭 1开启")
    private Integer locationDeviationFlag;

    @Min(value = 50, message = "{Min.HrAttSignInSettingSaveReqVo.locationDeviationMeters}")
    @Max(value = 5000, message = "{Max.HrAttSignInSettingSaveReqVo.locationDeviationMeters}")
    @ApiModelProperty("拜访地点偏差阈值（米），50~5000；flag=1 时必填")
    private Integer locationDeviationMeters;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.signDeviationFlag}")
    @ApiModelProperty("签到位置与签退位置偏差校验开关：0关闭 1开启")
    private Integer signDeviationFlag;

    @Min(value = 50, message = "{Min.HrAttSignInSettingSaveReqVo.signDeviationMeters}")
    @Max(value = 5000, message = "{Max.HrAttSignInSettingSaveReqVo.signDeviationMeters}")
    @ApiModelProperty("签到签退偏差阈值（米），50~5000；flag=1 时必填")
    private Integer signDeviationMeters;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.signOutLimitFlag}")
    @ApiModelProperty("签退时限校验开关：0关闭 1开启")
    private Integer signOutLimitFlag;

    @Min(value = 1, message = "{Min.HrAttSignInSettingSaveReqVo.signOutLimitHours}")
    @Max(value = 24, message = "{Max.HrAttSignInSettingSaveReqVo.signOutLimitHours}")
    @ApiModelProperty("签退时限（小时），1~24；flag=1 时必填")
    private Integer signOutLimitHours;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.durationLimitFlag}")
    @ApiModelProperty("外出工作持续时长校验开关：0关闭 1开启")
    private Integer durationLimitFlag;

    @Min(value = 1, message = "{Min.HrAttSignInSettingSaveReqVo.durationLimitMinutes}")
    @Max(value = 1440, message = "{Max.HrAttSignInSettingSaveReqVo.durationLimitMinutes}")
    @ApiModelProperty("持续时长阈值（分钟），1~1440；flag=1 时必填")
    private Integer durationLimitMinutes;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.requireObjectFlag}")
    @ApiModelProperty("要求选择拜访对象：0关闭 1开启")
    private Integer requireObjectFlag;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.requireImageFlag}")
    @ApiModelProperty("要求上传图片：0关闭 1开启")
    private Integer requireImageFlag;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.imageUploadType}")
    @ApiModelProperty("图片上传方式：1只能拍照 2拍照或相册上传")
    private Integer imageUploadType;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.imageUploadTiming}")
    @ApiModelProperty("图片上传时间：1仅签到 2仅签退 3签到签退都上传")
    private Integer imageUploadTiming;

    @NotNull(message = "{NotNull.HrAttSignInSettingSaveReqVo.requireFollowUpFlag}")
    @ApiModelProperty("要求填写跟进记录：0关闭 1开启；开启后跟进与签退共同成功或共同失败")
    private Integer requireFollowUpFlag;

    @Size(max = 500, message = "{Size.HrAttSignInSettingSaveReqVo.remark}")
    @ApiModelProperty("备注，0~500字")
    private String remark;
}
