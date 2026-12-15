package com.huake.erp.product.vo.resp;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.product.entity.PdInfoSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 产品图集表(PdImgAlbum)实体类
 *
 * @author sunxk
 * @since 2023-10-31
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PdImgAlbumVo", description = "产品图集VO")
public class PdImgAlbumVo extends PdImgAlbum {

    @Serial
    private static final long serialVersionUID = 907420055762944777L;

    @ApiModelProperty("产品分类中文名称")
    private String categoryCnName;

    @ApiModelProperty("产品分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("缩略图ID")
    private Long thumbnailFileId;

    @ApiModelProperty("缩略图路径")
    private String thumbnailFilePath;

    @ApiModelProperty("是否关联产品")
    private Boolean hasRelationPd;

    @ApiModelProperty("关联产品")
    private List<PdInfoSpu> pdList;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;

}

