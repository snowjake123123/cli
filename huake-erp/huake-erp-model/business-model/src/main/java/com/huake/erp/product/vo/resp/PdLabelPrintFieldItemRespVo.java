package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 标签打印字段项响应VO
 *
 * @author kimi
 * @since 2026-03-06
 */
@Getter
@Setter
@ApiModel(value = "PdLabelPrintFieldItemRespVo", description = "标签打印字段项")
public class PdLabelPrintFieldItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "字段编码", example = "pdCnModel")
    private String name;

    @ApiModelProperty(value = "字段值", example = "产品型号的值")
    private String value;

    public PdLabelPrintFieldItemRespVo() {
    }

    public PdLabelPrintFieldItemRespVo(String name, String value) {
        this.name = name;
        this.value = value;
    }
}
