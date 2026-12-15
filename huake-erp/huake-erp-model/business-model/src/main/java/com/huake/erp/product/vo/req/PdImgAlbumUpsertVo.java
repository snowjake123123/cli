package com.huake.erp.product.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdImgAlbum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 图集-图片
 *
 * @author xiaokang
 * @since 2023-11-01
 */
@Getter
@Setter
@ApiModel(value = "图集-图片", description = "产品图集VO")
public class PdImgAlbumUpsertVo extends PdImgAlbum {

    @Serial
    private static final long serialVersionUID = 8365782832910077100L;

    @ApiModelProperty(value = "主图id")
    private Long mainFileId;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
