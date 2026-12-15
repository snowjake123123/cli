package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 标签打印模板响应VO
 *
 * @author kimi
 * @since 2026-03-06
 */
@Getter
@Setter
@ApiModel(value = "PdLabelPrintTemplateRespVo", description = "标签打印模板")
public class PdLabelPrintTemplateRespVo {

    @ApiModelProperty(value = "模板ID", example = "1")
    private Integer templateId;

    @ApiModelProperty(value = "模板名称", example = "条形码模板")
    private String templateName;

    @ApiModelProperty(value = "条码类型：1-条形码，2-二维码，0-无条码", example = "1")
    private Integer barcodeType;

    @ApiModelProperty(value = "模板预览图URL（Base64或URL）")
    private String previewImage;

    @ApiModelProperty(value = "模板中的产品数据列表")
    private List<PdLabelPrintDataRespVo> dataList;

    @ApiModelProperty(value = "二维码图片Base64（当barcodeType为null时返回）")
    private String qrCodeImage;

    @ApiModelProperty(value = "条形码图片Base64（当barcodeType为null时返回）")
    private String barCodeImage;

    @ApiModelProperty(value = "模板字段列表（用于模板预览，格式为{name, value}）")
    private List<PdLabelPrintFieldItemRespVo> fieldList;
}
