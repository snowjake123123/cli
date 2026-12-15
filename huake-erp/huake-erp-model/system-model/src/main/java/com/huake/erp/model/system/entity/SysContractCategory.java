package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 合同分类表实体类
 *
 * @author antigravity
 * @since 2026-05-14
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_contract_category")
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysContractCategory", description = "合同分类表-实体类")
public class SysContractCategory extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分类id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("分类id")
    private Long categoryId;

    /**
     * 分类编码
     */
    @ApiModelProperty("分类编码")
    private String categoryCode;

    /**
     * 分类中文名称
     */
    @ApiModelProperty("分类中文名称")
    private String categoryCnName;

    /**
     * 分类英文名称
     */
    @ApiModelProperty("分类英文名称")
    private String categoryEnName;

    /**
     * 上级分类id
     */
    @ApiModelProperty("上级分类id")
    private Long parentId;

    /**
     * 合同类型 (1行政合同 2业务合同 3商务合同)
     * {@link com.huake.erp.model.base.enums.ContractTypeEnum}
     */
    @ApiModelProperty("合同类型")
    private Integer contractType;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 排序号
     */
    @ApiModelProperty("排序号")
    private Integer sort;

    /**
     * 是否内置数据（true-是，false-否）
     */
    @ApiModelProperty("是否内置数据")
    @TableField("is_init")
    private Boolean initData;


    @ApiModelProperty("是否启用")
    @TableField("is_enabled")
    private Boolean enabled;

}
