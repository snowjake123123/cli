package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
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
public class PdImgAlbumRelationPdSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 344246899026235117L;

    @ApiModelProperty("图库id")
    private Long albumId;

}
