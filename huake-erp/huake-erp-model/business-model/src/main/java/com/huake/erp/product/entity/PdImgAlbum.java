package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 产品图集表(PdImgAlbum)实体类
 *
 * @author sunxk
 * @since 2023-10-31
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "pd_img_album")
@ApiModel(value = "PdImgAlbum", description = "产品图集表")
public class PdImgAlbum extends BaseModel {

    @Serial
    private static final long serialVersionUID = 907420055762944777L;

    @ApiModelProperty("图集ID")
    @TableId
    private Long albumId;

    @ApiModelProperty("产品分类id")
    @NotNull(message = "{NotNull.PdImgAlbum.categoryId}")
    private Long categoryId;

    @ApiModelProperty("图集编码")
    private String albumCode;

    @ApiModelProperty("图集名称")
    @NotBlank(message = "{NotBlank.PdImgAlbum.albumName}")
    private String albumName;

    @ApiModelProperty("产品型号")
    private String pdModel;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织ID")
    private Long orgId;


}

