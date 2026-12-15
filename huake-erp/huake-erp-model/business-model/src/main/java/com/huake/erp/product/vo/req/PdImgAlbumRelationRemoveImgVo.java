package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 产品档案删除图片
 *
 * @author heyangyang
 * @since 2024-03-31
 */
@Getter
@Setter
@ToString
public class PdImgAlbumRelationRemoveImgVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6426287665925450918L;

    @ApiModelProperty(value = "产品id", required = true)
    @NotNull(message = "{NotNull.PdImgAlbumRelationRemoveImgVo.pdId}")
    private Long pdId;

    @ApiModelProperty(value = "产品skuId")
    private Long skuPdId;

    @ApiModelProperty(value = "图片id", required = true)
    @NotNull(message = "{NotNull.PdImgAlbumRelationRemoveImgVo.fileId}")
    private Long fileId;

}
