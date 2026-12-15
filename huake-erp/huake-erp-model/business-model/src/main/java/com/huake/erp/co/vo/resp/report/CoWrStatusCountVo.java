package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 工作报告中心-状态分组数量（Mapper 聚合结果）
 *
 * @author 苗朝府
 * @since 2026-10-21
 */
@Setter
@Getter
@ApiModel(value = "CoWrStatusCountVo", description = "工作报告中心-状态分组数量")
public class CoWrStatusCountVo implements Serializable {

    @ApiModelProperty("状态：1草稿 2已提交 3已审阅 4退回修改 5已归档")
    private Integer status;

    @ApiModelProperty("数量")
    private Long num;
}
