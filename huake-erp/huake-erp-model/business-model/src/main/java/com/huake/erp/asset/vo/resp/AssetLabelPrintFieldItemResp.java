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
 * 资产标签打印模板预览的字段项
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "AssetLabelPrintFieldItemResp", description = "资产标签打印字段项")
public class AssetLabelPrintFieldItemResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("字段编码")
    private String name;

    @ApiModelProperty("字段值（第一个勾选档案的实际值）")
    private String value;
}
