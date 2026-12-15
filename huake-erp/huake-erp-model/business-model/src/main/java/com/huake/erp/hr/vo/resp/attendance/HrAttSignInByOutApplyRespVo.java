package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 外出申请下签到记录响应（申请详情"外出到"卡片数据源）。
 *
 * @author lwk
 * @since 2026-09-29
 */
@Getter
@Setter
@ApiModel("外出申请下签到记录响应")
public class HrAttSignInByOutApplyRespVo {

    /**
     * 签到记录ID
     */
    @ApiModelProperty("签到记录ID")
    private Long id;

    /**
     * 状态：1签到中 2正常 3异常
     */
    @ApiModelProperty("状态：1签到中 2正常 3异常")
    private Integer status;

    /**
     * 签到时间
     */
    @ApiModelProperty("签到时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date signInTime;

    /**
     * 签退时间，未签退为空
     */
    @ApiModelProperty("签退时间，未签退为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date signOutTime;

    /**
     * 签到地点（地址名称）
     */
    @ApiModelProperty("签到地点")
    private String signInAddress;

    /**
     * 签退地址（地址名称），未签退为空
     */
    @ApiModelProperty("签退地点，未签退为空")
    private String signOutAddress;

    /**
     * 拜访对象ID，无对象为空
     */
    @ApiModelProperty("拜访对象ID，无对象为空")
    private Long objectId;

    /**
     * 拜访对象名称快照，无对象为空
     */
    @ApiModelProperty("拜访对象名称，无对象为空")
    private String objectName;
}
