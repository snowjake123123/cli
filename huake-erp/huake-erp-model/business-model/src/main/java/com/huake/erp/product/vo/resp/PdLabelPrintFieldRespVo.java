package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 标签打印字段选项响应VO
 *
 * @author kimi
 * @since 2026-03-06
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "PdLabelPrintFieldRespVo", description = "标签打印字段选项")
public class PdLabelPrintFieldRespVo {

    @ApiModelProperty(value = "字段编码", example = "pdCode")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称", example = "产品编码")
    private String fieldName;

    @ApiModelProperty(value = "排序号", example = "1")
    private Integer sortOrder;
}
