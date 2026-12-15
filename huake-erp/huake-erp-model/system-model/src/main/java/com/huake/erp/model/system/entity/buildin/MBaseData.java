package com.huake.erp.model.system.entity.buildin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 基础资料(MBaseData)实体类
 *
 * @author kimi
 * @since 2023-02-03
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "m_base_data")
@ApiModel(value = "MBaseData", description = "基础资料-实体类")
@EditModel
public class MBaseData extends BaseModel {

    private static final long serialVersionUID = 267176675344805883L;
    /**
     * 基础资料id
     */
    @ApiModelProperty("基础资料id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long baseDataId;
    /**
     * 编码
     */
    @ApiModelProperty("编码")
    private String baseDataCode;
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    @FieldName("英文名称")
    private String enName;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称")
    @FieldName("中文名称")
    private String cnName;
    /**
     * 启用禁用标志
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer status;
    private Integer sort;
    /**
     * 货币符号
     */
    @ApiModelProperty("货币符号")
    @FieldName("货币符号")
    private String currencySymbol;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    @FieldName("税率")
    private BigDecimal taxRate;
    /**
     * 税率
     */
    @ApiModelProperty("税率详情")
    @TableField(exist = false)
    private String taxRateDetail;
    /**
     * 航线
     */
    @ApiModelProperty("航线")
    private String airLine;
    /**
     * 基础资料类型
     */
    @ApiModelProperty("基础资料类型")
    private String baseDataType;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn = true;

    @TableField(exist = false)
    private Long tenantId;

    @ApiModelProperty("国家id")
    private Long countryId;

    @ApiModelProperty("国家id")
    private String countryName;

    @ApiModelProperty("缩写")
    private String abbreviation;

    @ApiModelProperty("应用单据")
    private String useBill;

}

