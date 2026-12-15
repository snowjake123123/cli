package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.product.entity.PdBom;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * BOM清单分页数据返回
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomProductPageVo extends PdBom implements Serializable {

    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "SKU产品编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty(value = "缩略图")
    private String mainImg;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "BOM类型0 bom产品 1 bom材料")
    private Integer bomType;

}
