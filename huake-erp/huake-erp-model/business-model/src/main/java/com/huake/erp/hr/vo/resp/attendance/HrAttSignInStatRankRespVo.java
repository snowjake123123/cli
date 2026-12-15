package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 签到排行分组，名称取组内最近签到快照。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttSignInStatRankRespVo {
    @ApiModelProperty("分组标识：用户ID、对象ID或历史部门ID；无部门为0")
    private Long id;
    @ApiModelProperty("排行维度：1人员 2对象 3部门")
    private Integer rankType;
    @ApiModelProperty("对象类型，仅对象排行有值；与id组成唯一标识")
    private Integer objectType;
    @ApiModelProperty("最近一条记录的名称快照；无部门名称为null")
    private String name;
    @ApiModelProperty("签到次数")
    private Long signInCount;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最近签到时间，UTC+8")
    private Date latestSignInTime;
    @ApiModelProperty("组内最近签到记录ID，点击详情时再次鉴权")
    private Long latestRecordId;
}
