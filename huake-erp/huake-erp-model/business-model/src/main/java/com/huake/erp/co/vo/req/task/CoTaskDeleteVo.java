package com.huake.erp.co.vo.req.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 删除任务Vo
 *
 * @author lw
 * @date 2024/10/30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskDeleteVo", description = "删除任务Vo")
public class CoTaskDeleteVo {

    /**
     * 任务id集合
     */
    @ApiModelProperty("任务id集合")
    private List<Long> taskIds;

    /**
     * 删除类型 0：仅删除当前任务 1：删除当前任务及所有子任务
     */
    @ApiModelProperty("删除类型 0：仅删除当前任务 1：删除当前任务及所有子任务")
    private Integer type;

}
