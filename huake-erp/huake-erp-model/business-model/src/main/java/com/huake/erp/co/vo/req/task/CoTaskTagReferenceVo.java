package com.huake.erp.co.vo.req.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 任务标签关联Vo
 *
 * @author lw
 * @since 2024-03-27
 **/
@Data
@ApiModel(value = "CoTaskTagReferenceVo", description = "任务标签关联Vo")
public class CoTaskTagReferenceVo {
    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Long taskId;

    /**
     * 标签id
     */
    @ApiModelProperty("标签id")
    private Long tagId;
    /**
     * 标签名称
     */
    @ApiModelProperty("标签名称")
    private String tagName;
    /**
     * 是否启用
     */
    @ApiModelProperty("是否启用 0启用 1停用")
    private Integer enable;
    /**
     * 颜色
     */
    @ApiModelProperty("颜色")
    private String color;
    /**
     * 序号
     */
    @ApiModelProperty("序号")
    private Integer sort;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

}
