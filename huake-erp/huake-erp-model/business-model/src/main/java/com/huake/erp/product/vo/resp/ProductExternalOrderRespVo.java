package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdInfoSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单产品信息返回
 *
 * @author heyangyang
 * @since 2023-03-02
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductExternalOrderRespVo", description = "产品分类返回对象")
public class ProductExternalOrderRespVo extends PdInfoSpu implements Serializable {


    @Serial
    private static final long serialVersionUID = 8818652708857242308L;

    /**
     * 产品主图地址
     */
    @ApiModelProperty("产品主图地址")
    private String pdFilePath;

    /**
     * 备货方式 0-库存 1-采购 2-生产
     */
    @ApiModelProperty(value = "备货方式，0-库存 1-采购 2-生产")
    private Integer stockUp;

    /**
     * 可用库存
     */
    @ApiModelProperty(value = "可用库存")
    private BigDecimal availableStock;

}
