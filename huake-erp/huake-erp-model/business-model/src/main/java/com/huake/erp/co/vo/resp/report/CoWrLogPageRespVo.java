package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-操作日志分页返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrLogPageRespVo", description = "工作报告中心-操作日志分页返回数据")
public class CoWrLogPageRespVo implements Serializable {

    @ApiModelProperty("日志ID")
    private Long logId;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("操作人姓名")
    private String operatorName;

    @ApiModelProperty("动作")
    private String action;

    @ApiModelProperty("对象类型 1规则 2模板 3报告")
    private Integer objectType;

    @ApiModelProperty("对象类型名称")
    private String objectTypeName;

    @ApiModelProperty("对象名称")
    private String objectName;

    @ApiModelProperty("备注")
    private String remark;
}
