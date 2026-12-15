package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * 标签打印数据响应VO
 *
 * @author kimi
 * @since 2026-03-06
 */
@Getter
@Setter
@ApiModel(value = "PdLabelPrintDataRespVo", description = "标签打印数据")
public class PdLabelPrintDataRespVo {

    @ApiModelProperty(value = "产品ID", example = "1001")
    private Long spuId;

    @ApiModelProperty(value = "产品编码", example = "PN-001")
    private String pdCode;

    @ApiModelProperty(value = "产品名称", example = "水杨酸")
    private String pdCnName;
    
    @ApiModelProperty(value = "产品英文名称", example = "水杨酸")
    private String pdEnName;

    @ApiModelProperty(value = "条码图片Base64（二维码或条形码）")
    private String barcodeImage;

    @ApiModelProperty(value = "标签内容数据（key为字段编码，value为字段值）")
    private Map<String, String> labelData;
}
