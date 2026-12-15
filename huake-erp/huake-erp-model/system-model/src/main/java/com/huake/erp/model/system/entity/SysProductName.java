package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品名称(SysProductName)实体类
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_product_name")
@ApiModel(value = "SysProductName", description = "产品名称-实体类")
public class SysProductName extends BaseModel {
    private static final long serialVersionUID = -94447500573116202L;
    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id")
    @TableId(type = IdType.ASSIGN_ID, value = "product_name_id")
    private Long productNameId;
    /**
     * 产品名称名称
     */
    @ApiModelProperty("产品名称名称")
    private String productName;
    /**
     * 所属组织
     */
    @ApiModelProperty("所属组织id,新增修改不填")
    private Long orgId;
    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer status;

}

