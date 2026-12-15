package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 标签打印设置请求VO
 *
 * @author kimi
 * @since 2026-03-06
 */
@Getter
@Setter
@ApiModel(value = "PdLabelPrintSettingReqVo", description = "标签打印设置")
public class PdLabelPrintSettingReqVo {

    @ApiModelProperty(value = "条码规格：1-条形码，2-二维码，null-未选择", example = "1")
    private Integer barcodeType;

    @ApiModelProperty(value = "标签模板类型：1-样式1(二维码在上，产品名称+拼音，标签内容在下)，2-样式2(产品名称在上，二维码在下)，3-样式3(产品名称在上，条码在上)，4-样式4(条码在下)，5-样式5(无条码，仅标签)，6-样式6(无条码，只有产品名称和标签内容)", example = "1")
    private Integer templateType;

    @ApiModelProperty(value = "选择的标签内容字段列表（有序）", required = true)
    @NotEmpty(message = "请至少选择一项标签内容")
    private List<String> selectedFields;

    @ApiModelProperty(value = "选中的产品id列表", required = true)
    @NotEmpty(message = "请选择要打印的产品")
    private List<Long> spuIds;

    @ApiModelProperty(value = "页码，从1开始", example = "1")
    private Integer pageNum = 1;

    @ApiModelProperty(value = "每页大小", example = "10")
    private Integer pageSize = 10;
}
