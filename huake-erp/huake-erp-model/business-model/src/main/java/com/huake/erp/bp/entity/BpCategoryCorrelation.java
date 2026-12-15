package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务伙伴分类关联信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("bp_category_correlation")
@ApiModel(value = "业务伙伴分类关联实体类")
public class BpCategoryCorrelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 3712819314544020759L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "业务伙伴分类id")
    @TableField("category_id")
    private Long categoryId;

    @ApiModelProperty(value = "关联id")
    @TableField("obj_id")
    private Long objId;

    @ApiModelProperty(value = "关联类型 0-供货商 1-承运商 2-服务商  枚举维护")
    @TableField("obj_type")
    private Integer objType;


}
