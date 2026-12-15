package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存盘点计划相关产品信息响应实体类
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点计划相关产品信息响应实体类")
public class WmsCheckProductPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品skuPdId")
    private Long skuPdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓内现存库存数量")
    private BigDecimal inventoryQty;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;
}
