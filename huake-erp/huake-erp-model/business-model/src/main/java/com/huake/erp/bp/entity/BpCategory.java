package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 业务伙伴分类信息实体类
 * 供货商   0
 * 承运商   1
 * 服务商 2
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "bp_category")
@ApiModel(value = "BpCategory", description = "业务伙伴分类信息实体类")
public class BpCategory extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5165978843674176924L;

    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    @TableField("category_code")
    private String categoryCode;

    @ApiModelProperty("上级分类编号")
    @TableField("parent_id")
    private Long parentId;

    @ApiModelProperty("分类名称")
    @TableField("category_name")
    private String categoryName;

    @ApiModelProperty("关联类型")
    @TableField("obj_type")
    private Integer objType;

    @ApiModelProperty("是否是初始化数据（true-是，false-不是）")
    @TableField("is_init")
    private Boolean initData;

    @ApiModelProperty("备注")
    @TableField("remarks")
    private String remarks;

    @ApiModelProperty("子类目集合")
    @TableField(exist = false)
    private List<BpCategory> children;

    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

    @ApiModelProperty("父节点名称")
    @TableField(exist = false)
    private String parentName;

    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("排序")
    @TableField("sort")
    private Integer sort;

}
