package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 设置产品档案主图信息
 *
 * @author heyangyang
 * @since 2024-03-31
 */
@Getter
@Setter
@ToString
public class PdImgAlbumRelationMainImgReqVo implements Serializable {

    @ApiModelProperty(value = "产品id", required = true)
    @NotNull(message = "{NotNull.PdImgAlbumRelationMainImgReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty(value = "产品skuid")
    private Long skuPdId;

    @ApiModelProperty(value = "业务关联文件id", required = true)
    private Long id;

    @ApiModelProperty("是否主图")
    private Boolean isMain;

}

