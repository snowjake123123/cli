package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产档案标签打印入参（3.26 模板预览与 3.27 下载 PDF 共用）
 * <p>
 * 只按勾选的档案取数，不支持按列表筛选条件整批打印；标签顺序即 {@code assetIds} 的提交顺序。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetLabelPrintReqVo", description = "资产档案标签打印设置")
public class AssetLabelPrintReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("条码规格 1条形码 2二维码，空=未选择（传了 templateType 时以模板样式自带的条码形态为准）")
    private Integer barcodeType;

    @ApiModelProperty("标签模板 1样式1(二维码在上，资产名称在下) 2样式2(资产名称在上，二维码在下) "
            + "3样式3(资产名称在上，条码在上) 4样式4(条码在下) 5样式5(无条码，仅标签) 6样式6(无条码，资产名称和标签内容)")
    private Integer templateType;

    @ApiModelProperty(value = "标签内容字段编码列表（有序），取值见 3.25", required = true)
    @NotEmpty(message = "请至少选择一项标签内容")
    private List<String> selectedFields;

    @ApiModelProperty(value = "勾选的资产档案id集合", required = true)
    @NotEmpty(message = "请选择要打印的资产")
    private List<Long> assetIds;

    @ApiModelProperty("页码，从1开始（只作用于 3.26 模板列表分页）")
    private Integer pageNum = 1;

    @ApiModelProperty("每页大小（只作用于 3.26 模板列表分页）")
    private Integer pageSize = 10;
}
