package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 产品和图库关联表(PdImgAlbumRelation)实体类
 *
 * @author sunxk
 * @since 2023-11-02
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "pd_img_album_relation")
@ApiModel(value = "PdImgAlbumRelation", description = "产品和图库关联表")
public class PdImgAlbumRelation extends BaseModel {

    @Serial
    private static final long serialVersionUID = 450554441482153631L;

    @ApiModelProperty("关联ID")
    @TableId
    private Long relationId;

    @ApiModelProperty("产品ID")
    @NotNull(message = "{NotNull.PdImgAlbumRelation.pdId}")
    private Long pdId;

    @ApiModelProperty("产品skuID")
    private Long skuPdId;

    @ApiModelProperty("产品skuCode")
    @TableField(exist = false)
    private String skuPdCode;

    @ApiModelProperty("图库ID")
    @NotNull(message = "{NotNull.PdImgAlbumRelation.albumId}")
    private Long albumId;

    @ApiModelProperty("图库编码")
    @TableField(exist = false)
    private String albumCode;

    @ApiModelProperty("产品分类中文名称")
    @TableField(exist = false)
    private String categoryCnName;

    @ApiModelProperty("产品分类英文名称")
    @TableField(exist = false)
    private String categoryEnName;

    @ApiModelProperty("主图id(取关联图片中的id)")
    private Long itemId;

    @ApiModelProperty("主图片路径")
    @TableField(exist = false)
    private String imgMainPath;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

    @TableField(exist = false)
    private String createName;

}

