package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商转采购参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-13
 */
@Getter
@Setter
@ToString
@ApiModel("供货商转采购参数实体类")
public class BpSupplierInfoReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2482066248487236522L;

    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    @NotNull(message = "{NotNull.BpSupplierInfoReqVo.supplierId}")
    private Long supplierId;
    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    @NotBlank(message = "{NotBlank.BpSupplierInfoReqVo.supplierCode}")
    private String supplierCode;
    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    @NotBlank(message = "{NotBlank.BpSupplierInfoReqVo.supplierName}")
    private String supplierName;


}
