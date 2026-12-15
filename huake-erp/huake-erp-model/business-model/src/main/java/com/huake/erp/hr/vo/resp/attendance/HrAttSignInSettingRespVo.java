package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤-签到设置响应（GET /sign-in/setting）。
 *
 * <p>返回当前生效设置行（version_status=1）全字段；当组织无任何设置行时（首次进入）</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("行政考勤-签到设置响应")
public class HrAttSignInSettingRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("当前生效行ID（首次未保存时为后端预留ID，保存后回写）")
    private Long id;

    @ApiModelProperty("版本号（并发 CAS 防覆盖凭据，保存时回传）")
    private Integer versionNo;

    @ApiModelProperty("最后修改时间，仅用于审计展示")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("签到/签退与拜访地点偏差校验：0关闭 1开启")
    private Integer locationDeviationFlag;

    @ApiModelProperty("拜访地点偏差阈值（米），50~5000")
    private Integer locationDeviationMeters;

    @ApiModelProperty("签到位置与签退位置偏差校验：0关闭 1开启")
    private Integer signDeviationFlag;

    @ApiModelProperty("签到签退偏差阈值（米），50~5000")
    private Integer signDeviationMeters;

    @ApiModelProperty("签退时限校验：0关闭 1开启")
    private Integer signOutLimitFlag;

    @ApiModelProperty("签退时限（小时），1~24")
    private Integer signOutLimitHours;

    @ApiModelProperty("外出工作持续时长校验：0关闭 1开启")
    private Integer durationLimitFlag;

    @ApiModelProperty("持续时长阈值（分钟），1~1440")
    private Integer durationLimitMinutes;

    @ApiModelProperty("要求选择拜访对象：0关闭 1开启")
    private Integer requireObjectFlag;

    @ApiModelProperty("要求上传图片：0关闭 1开启")
    private Integer requireImageFlag;

    @ApiModelProperty("图片上传方式：1只能拍照 2拍照或相册上传")
    private Integer imageUploadType;

    @ApiModelProperty("图片上传时间：1仅签到 2仅签退 3签到签退都上传")
    private Integer imageUploadTiming;

    @ApiModelProperty("要求填写跟进记录：0关闭 1开启")
    private Integer requireFollowUpFlag;

    @ApiModelProperty("备注")
    private String remark;
}
