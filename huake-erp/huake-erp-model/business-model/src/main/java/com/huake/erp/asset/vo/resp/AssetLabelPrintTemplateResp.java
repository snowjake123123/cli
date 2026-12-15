package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产标签打印模板（3.26 分页记录）
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetLabelPrintTemplateResp", description = "资产标签打印模板")
public class AssetLabelPrintTemplateResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("模板样式 1-6")
    private Integer templateId;

    @ApiModelProperty("模板名称")
    private String templateName;

    @ApiModelProperty("条码类型 1条形码 2二维码 0无条码")
    private Integer barcodeType;

    @ApiModelProperty("模板预览图URL（预留，当前不返回）")
    private String previewImage;

    @ApiModelProperty("该模板下的标签数据（顺序即勾选顺序）")
    private List<AssetLabelPrintDataResp> dataList;

    @ApiModelProperty("示例二维码图片Base64")
    private String qrCodeImage;

    @ApiModelProperty("示例条形码图片Base64")
    private String barCodeImage;

    @ApiModelProperty("模板字段列表（取第一个勾选档案的实际值，供样式预览）")
    private List<AssetLabelPrintFieldItemResp> fieldList;
}
