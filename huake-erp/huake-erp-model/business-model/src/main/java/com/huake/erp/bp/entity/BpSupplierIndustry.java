package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商主营行业关联实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-31
 */
@Data
@ApiModel("供货商主营行业关联实体类")
@TableName("bp_supplier_industry")
public class BpSupplierIndustry implements Serializable {

    @Serial
    private static final long serialVersionUID = -1010774963889901209L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    @TableField("supplier_id")
    private Long supplierId;

    /**
     * 主营行业id 根据主营行业表主键后续进行修改
     */
    @ApiModelProperty("主营行业id")
    @TableField("industry_id")
    private Long industryId;

}
