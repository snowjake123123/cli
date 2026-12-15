package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产标签打印字段选项
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "AssetLabelPrintFieldResp", description = "资产标签打印字段选项")
public class AssetLabelPrintFieldResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段编码，提交标签打印时原样回传")
    private String fieldCode;

    @ApiModelProperty("字段名称（已按语言环境翻译）")
    private String fieldName;

    @ApiModelProperty("排序号")
    private Integer sortOrder;
}
