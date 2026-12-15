package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;

/**
 * 厂家条码新增或更新请求。
 * <p>新增模式：{@code barcodeId} 为空，服务端固定 {@code status=0}，忽略 {@code status/reasonRemark}。
 * 更新模式：{@code barcodeId} 非空，忽略条码编号、码制、SKU 与包装规格（不可修改），
 * 生效字段为 {@code remark/primaryFlag/status}；{@code status=1} 停用必须提供 {@code reasonRemark}。</p>
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodeSaveReqVo")
public class PdBarcodeSaveReqVo {

    @ApiModelProperty(value = "条码ID")
    private Long barcodeId;

    @Size(max = 64)
    @ApiModelProperty(value = "条码编号")
    private String barcode;

    @ApiModelProperty(value = "条码码制：1 EAN-13，2 ITF-14，3 CODE128")
    private Integer symbology;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "包装规格ID")
    private Long packageId;

    @ApiModelProperty(value = "是否主码：true 设为主码，false 取消主码")
    private Boolean primaryFlag;

    @ApiModelProperty(value = "状态：0 启用，1 停用")
    private Integer status;

    @Size(max = 200)
    @ApiModelProperty(value = "停用原因")
    private String reasonRemark;

    @ApiModelProperty(value = "备注")
    private String remark;
}
