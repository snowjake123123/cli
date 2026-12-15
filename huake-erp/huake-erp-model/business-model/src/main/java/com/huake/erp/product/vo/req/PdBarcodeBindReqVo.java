package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 手机现场绑定厂家条码请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodeBindReqVo")
public class PdBarcodeBindReqVo {

    @ApiModelProperty(value = "条码编号，长度1~64", required = true)
    @NotBlank
    @Size(max = 64)
    private String barcode;

    @ApiModelProperty(value = "条码码制：1 EAN-13，2 ITF-14，3 CODE128", required = true)
    @NotNull
    private Integer symbology;

    @ApiModelProperty(value = "SKU产品ID", required = true)
    @NotNull
    private Long skuPdId;

    @ApiModelProperty(value = "包装规格ID", required = true)
    @NotNull
    private Long packageId;

    @ApiModelProperty(value = "是否设为主码，默认false")
    private Boolean primaryFlag = false;

    @ApiModelProperty(value = "备注")
    private String remark;
}
