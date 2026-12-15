package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 合同和分类关联表
 *
 * @author antigravity
 * @since 2026-05-15
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_contract_category_relation")
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysContractCategoryRelation", description = "合同和分类关联表-实体类")
public class SysContractCategoryRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("关联ID")
    private Long id;

    /**
     * 分类id
     */
    @ApiModelProperty("分类id")
    private Long categoryId;

    /**
     * 合同ID
     */
    @ApiModelProperty("合同ID")
    private Long contractId;

}
