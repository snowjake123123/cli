package com.huake.erp.model.system.entity.buildin;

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
import java.math.BigDecimal;

/**
 * 计量单位内置信息表(MMeteringUnit)实体类
 *
 * @author kimi
 * @since 2022-11-22
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "m_metering_unit")
@ToString(callSuper = true)
@ApiModel(value = "MMeteringUnit", description = "计量单位实体-内置")
public class MMeteringUnit extends BaseModel {
    @Serial
    private static final long serialVersionUID = 342635265374279525L;

    @ApiModelProperty(value = "计量单位id")
    @TableId(value = "unit_id", type = IdType.ASSIGN_ID)
    private Long unitId;

    @ApiModelProperty(value = "计量单位名称")
    @TableField(value = "unit_name_cn")
    private String unitNameCn;

    @ApiModelProperty(value = "计量单位英文名称")
    @TableField(value = "unit_name_en")
    private String unitNameEn;

    private Integer sort;

    @ApiModelProperty("单位符号")
    @TableField(value = "unit_symbol")
    private String unitSymbol;

//    @ApiModelProperty(value = "计量单位类别")
//    @TableField(value = "unit_type")
//    private Integer unitType;

    @ApiModelProperty("计量单位名称，多选以逗号分隔")
    @TableField(value = "unit_type_name")
    private String unitTypeName;

    @ApiModelProperty("最小比值")
    @TableField(value = "min_ratio")
    private BigDecimal minRatio;

    @ApiModelProperty(value = "计量单位状态")
    @TableField(value = "unit_status")
    private Integer unitStatus;

    @TableField(value = "remarks")
    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn = false;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(exist = false)
    private Long tenantId;
}

