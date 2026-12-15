package com.huake.erp.co.vo.resp.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 任务分类数量返回数据
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@ApiModel(value = "CoTaskTemplateRespVo", description = "任务模板分类数量返回数据")
public class CoTaskTemplateRespVo {

    /**
     * 全部
     */
    @ApiModelProperty("全部")
    private Long total;

    /**
     * 常用的
     */
    @ApiModelProperty("常用的")
    private Long latestNum;
}
