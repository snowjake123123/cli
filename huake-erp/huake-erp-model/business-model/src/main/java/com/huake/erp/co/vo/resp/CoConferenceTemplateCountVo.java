package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 会议分类数量返回数据
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@ApiModel(value = "CoConferenceTemplateCountVo", description = "会议模板分类数量返回数据")
public class CoConferenceTemplateCountVo {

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
