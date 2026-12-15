package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-09-19
 */

@Getter
@Setter
public class PdImgAlbumRelationPdRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4789151472212010609L;

    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    private Long skuPdId;

    @ApiModelProperty("缩略图ID")
    private Long thumbnailFileId;

    @ApiModelProperty("缩略图路径")
    private String thumbnailFilePath;

    @ApiModelProperty(value = "产品sku编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;


    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;


}
