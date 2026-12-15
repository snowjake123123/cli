package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * APP 工作签到签退响应（幂等重放返回与首次相同的结果）。
 *
 * @author lwk
 * @since 2026-09-28
 */
@Getter
@Setter
@ApiModel("APP工作签到签退响应")
public class HrAttSignInSignOutRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("签到记录ID")
    private Long signInId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退时间（服务端时间）")
    private Date signOutTime;

    @ApiModelProperty("签退地址名称")
    private String signOutAddress;

    @ApiModelProperty("持续时长（分钟）")
    private Integer durationMinutes;

    @ApiModelProperty("持续时长文案：'X 小时 Y 分'")
    private String durationText;

    @ApiModelProperty("状态：2正常 3异常")
    private Integer status;

    @ApiModelProperty("是否已填写跟进：0否 1是")
    private Integer followUpFlag;

    @ApiModelProperty("异常原因原文（多个逗号分隔，来自固定四项枚举）")
    private String abnormalReason;
}
