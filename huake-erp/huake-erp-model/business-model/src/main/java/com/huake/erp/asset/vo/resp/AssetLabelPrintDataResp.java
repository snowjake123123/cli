package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 资产标签打印的单条标签数据
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetLabelPrintDataResp", description = "资产标签打印数据")
public class AssetLabelPrintDataResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编号（同时是条码/二维码内容）")
    private String billCode;

    @ApiModelProperty("资产名称（标签主标题）")
    private String assetName;

    @ApiModelProperty("条码图片Base64（一维码或二维码，未选条码规格时为空）")
    private String barcodeImage;

    @ApiModelProperty("标签内容，key 为已翻译的字段名，顺序即 selectedFields 顺序")
    private Map<String, String> labelData = new LinkedHashMap<>();
}
