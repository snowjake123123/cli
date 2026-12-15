package com.huake.erp.product.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 产品图片信息表(PdImgItem)实体类
 *
 * @author sunxk
 * @since 2023-11-01
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PdImgItem", description = "产品图片信息表")
public class PdImgItem extends BaseModel {

    @Serial
    private static final long serialVersionUID = -54709331137821841L;

    @ApiModelProperty("主键id")
    private Long itemId;

    @ApiModelProperty("图库ID")
    private Long albumId;

    @ApiModelProperty("产品图库分类")
    @TableField(exist = false)
    private String categoryName;

    @ApiModelProperty("图库编码")
    @TableField(exist = false)
    private String albumCode;

    @ApiModelProperty("文件ID")
    @NotNull(message = "{NotNull.PdImgItem.fileId}")
    private Long fileId;

    @ApiModelProperty("源文件名称")
    @TableField(exist = false)
    private String fileRealName;

    @ApiModelProperty("外部文件名称")
    @TableField(exist = false)
    private String objFileName;

    @ApiModelProperty("文件大小")
    @TableField(exist = false)
    private String fileSize;

    @ApiModelProperty("文件类型")
    @TableField(exist = false)
    private String fileExt;

    @ApiModelProperty("图片类型 1-图片细节图 2-单品包装图")
    @NotNull(message = "{NotNull.PdImgItem.imgType}")
    private Integer imgType;

    @ApiModelProperty("图片路径")
    @TableField(exist = false)
    private String imgPath;

    @ApiModelProperty("图片原始名称")
    @TableField(exist = false)
    private String imgName;

    @ApiModelProperty("是否主图")
    @TableField(exist = false)
    private Boolean isMainImg = false;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("业务关联文件关系表id")
    private Long id;

}

