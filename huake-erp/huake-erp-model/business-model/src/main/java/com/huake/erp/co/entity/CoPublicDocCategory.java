package com.huake.erp.co.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 公共文档分类表(CoPublicDocCategory)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_public_doc_category")
@ApiModel(value = "CoPublicDocCategory", description = "公共文档分类表-实体类")
public class CoPublicDocCategory extends BaseModel {
    private static final long serialVersionUID = 401150713236129425L;
    /**
     * 分类id
     */
    @ApiModelProperty("分类id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long categoryId;
    /**
     * 分类编码
     */
    @ApiModelProperty("分类编码")
    private String categoryCode;
    /**
     * 产品分类中文名称
     */
    @ApiModelProperty("分类中文名称")
    private String categoryCnName;
    /**
     * 产品分类英文名称
     */
    @ApiModelProperty("分类英文名称")
    private String categoryEnName;
    /**
     * 上级分类id
     */
    @ApiModelProperty("上级分类id")
    private Long parentId;
    /**
     * 排序方式
     */
    @ApiModelProperty("排序方式")
    private Integer sort;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("用户id")
    @TableField(exist = false)
    private List<Long> userIds;

    @ApiModelProperty("部门id")
    @TableField(exist = false)
    private List<Long> deptIds;
}

