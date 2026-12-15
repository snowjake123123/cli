package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品信息公共基础字段
 *
 * @author xiaokang
 * @since 2023-09-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsProductCommonBase", description = "产品信息公共基础字段")
public class WmsProductCommonBase implements Serializable {

    @Serial
    private static final long serialVersionUID = -6814323855461119967L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品skuPdId，新增必填修改不填")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;


}
