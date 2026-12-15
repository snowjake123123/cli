package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤确认单列表响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤确认单列表响应")
public class HrAttConfirmPageRespVo {
    @ApiModelProperty("确认单ID")
    private Long id;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("考勤月份，格式 yyyy-MM")
    private String statMonth;
    @ApiModelProperty("考勤数据截止时间")
    private Date dataDeadline;
    @ApiModelProperty("确认人数")
    private Integer confirmCount;
    @ApiModelProperty("已发送人数")
    private Integer sentCount;
    @ApiModelProperty("已撤回人数")
    private Integer withdrawnCount;
    @ApiModelProperty("已发送未确认人数")
    private Integer unconfirmedCount;
    @ApiModelProperty("已确认人数")
    private Integer confirmedCount;
    @ApiModelProperty("创建人姓名")
    private String createName;
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;
}
