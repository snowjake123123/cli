package com.huake.erp.model.system.entity;


import com.baomidou.mybatisplus.annotation.IdType;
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
 * 文档分类授权关联表----部门用户一体(DocCategoryAuthorize)实体类
 *
 * @author kimi
 * @since 2023-11-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "doc_category_authorize")
@ApiModel(value = "DocCategoryAuthorize", description = "文档分类授权关联表----部门用户一体-实体类")
public class DocCategoryAuthorize implements Serializable {

    @Serial
    private static final long serialVersionUID = 422386046496345340L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 授权主体id
     */
    @ApiModelProperty("授权主体id")
    private Long objId;
    /**
     * 授权主体 0产品分类1公共文档分类2公共文档3产品手册
     */
    @ApiModelProperty("授权主体 0产品分类1公共文档分类2公共文档3产品手册")
    private Integer objType;
    /**
     * 部门或用户id 被授权者id
     */
    @ApiModelProperty("部门或用户id 被授权者id")
    private Long deptOrUserId;
    /**
     * 部门还是用户 0用户1部门，被授权者类型
     */
    @ApiModelProperty("部门还是用户 0用户1部门，被授权者类型")
    private Integer deptOrUser;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}

