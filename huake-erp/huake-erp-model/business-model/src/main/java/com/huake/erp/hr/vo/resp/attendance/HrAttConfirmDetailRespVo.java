package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 考勤确认单详情响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
public class HrAttConfirmDetailRespVo {
    @ApiModelProperty("确认单ID")
    private Long id;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("考勤月份，格式 yyyy-MM")
    private String statMonth;
    @ApiModelProperty("是否包含月份内离职人员：0否 1是")
    private Integer includeResignFlag;
    @ApiModelProperty("考勤数据截止时间")
    private Date dataDeadline;
    @ApiModelProperty("创建人姓名")
    private String createName;
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
    @ApiModelProperty("当前权限内确认人数，不受详情页签分页影响")
    private Integer confirmCount;
    @ApiModelProperty("当前未发送人数")
    private Integer unsentCount;
    @ApiModelProperty("当前已发送人数")
    private Integer sentCount;
    @ApiModelProperty("当前已撤回人数")
    private Integer withdrawnCount;
    @ApiModelProperty("当前已发送且未确认人数")
    private Integer unconfirmedCount;
    @ApiModelProperty("当前确认状态为已确认的人数，包含已确认后撤回人员")
    private Integer confirmedCount;
    @ApiModelProperty("人员列表")
    private List<HrAttConfirmEmployeeRespVo> employees;
}
