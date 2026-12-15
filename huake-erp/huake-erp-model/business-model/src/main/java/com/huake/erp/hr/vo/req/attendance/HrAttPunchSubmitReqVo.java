package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * APP 统一打卡请求。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP统一打卡请求")
public class HrAttPunchSubmitReqVo {

    @NotNull(message = "{NotNull.HrAttPunchSubmitReqVo.operateType}")
    @ApiModelProperty("操作类型：1首次 2更新 3自动")
    private Integer operateType;

    @NotNull(message = "{NotNull.HrAttPunchSubmitReqVo.nodeId}")
    @ApiModelProperty("当前打卡节点ID")
    private Long nodeId;

    @ApiModelProperty("是否外勤打卡：0否 1是（外勤时定位/Wi-Fi 不校验，走外勤审批）")
    private Integer fieldFlag;

    @NotBlank(message = "{NotBlank.HrAttPunchSubmitReqVo.deviceId}")
    @ApiModelProperty("设备唯一标识")
    private String deviceId;

    @ApiModelProperty("设备名称摘要（设备型号，如 iPhone 17 Pro；新建绑定时保存）")
    private String deviceSummary;

    @ApiModelProperty("位置名称")
    private String locationName;

    /**
     * 设备上报的现场经度，须与纬度同时提供，Wi-Fi未命中时用于GPS匹配。
     */
    @ApiModelProperty("现场经度，与纬度同时提供；普通打卡Wi-Fi未命中时尝试GPS范围匹配")
    private Double longitude;

    /**
     * 设备上报的现场纬度，须与经度同时提供。
     */
    @ApiModelProperty("现场纬度，与经度同时提供")
    private Double latitude;

    @ApiModelProperty("定位精度，米")
    private Double locationAccuracy;

    /**
     * 设备上报的Wi-Fi名称，须与BSSID同时提供，普通打卡优先尝试Wi-Fi匹配。
     */
    @ApiModelProperty("现场Wi-Fi名称SSID，与BSSID同时提供；普通打卡优先尝试Wi-Fi匹配")
    private String wifiSsid;

    /**
     * 设备上报的Wi-Fi设备标识，须与SSID同时提供。
     */
    @ApiModelProperty("现场Wi-Fi设备标识BSSID，与SSID同时提供")
    private String wifiBssid;

    @ApiModelProperty("外勤备注")
    private String remark;

    @ApiModelProperty("打卡照片；新增、删除和修改关系均通过统一文件服务处理")
    private BizFileReq fileReq;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

}
