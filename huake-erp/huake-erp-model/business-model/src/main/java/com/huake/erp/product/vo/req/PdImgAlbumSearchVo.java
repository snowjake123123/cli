package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * PdImgAlbumSearchVo
 *
 * @author xiaokang
 * @since 2023-11-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PdImgAlbumSearchVo", description = "图库搜索条件")
public class PdImgAlbumSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 8365782832910077100L;

    @ApiModelProperty("产品分类id")
    private Long categoryId;

}
