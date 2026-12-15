package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdImgAlbumRelationItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产品图
 *
 * @author sunxk
 * @since 2023-10-31
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "PdImgItemVo", description = "图片VO")
public class PdImgAlbumRelationItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 907420055762944777L;

    @ApiModelProperty("图片类型")
    private Integer imgType;

    @ApiModelProperty("图片列表")
    private List<PdImgAlbumRelationItem> imgItems;

}

