package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 假期类型分页列表响应。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期类型分页列表响应")
public class HrAttLeaveTypePageRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("假期名称")
    private String leaveName;

    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假")
    private Integer templateType;

    @ApiModelProperty("模板类型名称")
    private String templateTypeName;

    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("时长单位名称")
    private String durationUnitName;

    @ApiModelProperty("是否限额：0否 1是")
    private Integer limitFlag;

    @ApiModelProperty("是否带薪：0否 1是")
    private Integer paidFlag;

    @ApiModelProperty("状态：0启用 1停用")
    private Integer status;

    @ApiModelProperty("状态名称")
    private String statusName;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名，系统初始化为「系统创建」（操作人 -1）")
    private String createName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
