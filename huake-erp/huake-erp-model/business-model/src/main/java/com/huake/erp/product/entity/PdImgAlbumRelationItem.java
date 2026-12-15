package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 产品图片信息表
 *
 * @author heyangyang
 * @since 2024-03-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_img_album_relation_item")
@ApiModel(value = "PdImgAlbumRelationItem对象", description = "产品图片信息表")
public class PdImgAlbumRelationItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "item_id", type = IdType.ASSIGN_ID)
    private Long itemId;

    /**
     * 图库产品关联表id
     */
    @ApiModelProperty(value = "图库产品关联表id")
    private Long relationId;

    /**
     * 文件ID
     */
    @ApiModelProperty(value = "文件ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long relatedId;

    @TableField(exist = false)
    private Long fileId;
    /**
     * 图片类型 1-图片细节图 2-单品包装图
     */
    @ApiModelProperty(value = "图片类型 0- 手动上传主图 1-图片细节图 2-单品包装图")
    private Integer imgType;

    /**
     * 创建者
     */
    @ApiModelProperty(value = "创建者")
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新者
     */
    @ApiModelProperty(value = "更新者")
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;


    @ApiModelProperty("是否主图")
    @TableField(exist = false)
    private Boolean isMainImg = false;

    @ApiModelProperty("文件路径")
    @TableField(exist = false)
    private String filePath;

    @ApiModelProperty("文件名称")
    @TableField(exist = false)
    private String fileRealName;

}
