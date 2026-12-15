package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-项目方案ID参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectIdReqVo", description = "工作报告中心-项目方案ID参数")
public class CoWrProjectIdReqVo implements Serializable {

    @ApiModelProperty("项目方案ID")
    private Long projectId;

    @ApiModelProperty("项目方案ID集合（批量删除）")
    private List<Long> projectIds;
}
