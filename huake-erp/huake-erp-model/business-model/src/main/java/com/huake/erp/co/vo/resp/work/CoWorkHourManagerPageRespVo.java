package com.huake.erp.co.vo.resp.work;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 计划管理列表返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWorkHourManagerPageRespVo", description = "计划管理列表返回数据")
public class CoWorkHourManagerPageRespVo implements Serializable {

    /**
     * 用户名称
     */
    @ApiModelProperty("用户名称")
    private String name;

    /**
     * 预计工时
     */
    @ApiModelProperty("预计工时")
    private Double estimatedWorkHourTotal;

    /**
     * 实际工时
     */
    @ApiModelProperty("实际工时")
    private Double actualWorkHourTotal;

    /**
     * 工作项数
     */
    @ApiModelProperty("工作项数")
    private Integer workCount;

    /**
     * 工作项id集合
     */
    @ApiModelProperty("工作项id集合")
    private List<Long> workIds;

    /**
     * 工作项id
     */
    @ApiModelProperty("工作项id（逗号隔开）")
    private String idList;

}
