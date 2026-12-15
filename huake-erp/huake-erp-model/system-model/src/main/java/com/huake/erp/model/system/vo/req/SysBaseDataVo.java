package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.validation.BDCommonGroup;
import com.huake.erp.model.base.validation.BDCurrencyGroup;
import com.huake.erp.model.base.validation.BDTaxRateGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 基础资料新增修改类
 *
 * @author kimi
 * @since 2023-02-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysBaseDataVo", description = "基础资料新增修改类")
@EditModel
public class SysBaseDataVo implements Serializable {
    private static final long serialVersionUID = 267176675344805883L;
    /**
     * 基础资料id
     */
    @ApiModelProperty("基础资料id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysBaseDataVo.baseDataId}")
    private Long baseDataId;
    /**
     * 编码
     */
    @ApiModelProperty("编码")
    @FieldName(value = "编码")
    private String baseDataCode;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称,不需要可不传")
    @NotBlank(groups = {BDCommonGroup.class}, message = "{NotBlank.SysBaseDataVo.cnName}")
    @Size(message = "{Size.SysBaseDataVo.cnName}", max = 100)
    @FieldName("中文名称")
    private String cnName;
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    @Size(message = "{Size.SysBaseDataVo.enName}", max = 100)
    @FieldName("英文名称")
    private String enName;
    /**
     * 启用禁用标志
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer status;
    /**
     * 货币符号
     */
    @ApiModelProperty("货币符号，币别新增修改必填")
    @NotBlank(groups = {BDCurrencyGroup.class}, message = "{NotBlank.SysBaseDataVo.currencySymbol}")
    @Size(message = "{Size.SysBaseDataVo.currencySymbol}", max = 100)
    @FieldName("货币符号")
    private String currencySymbol;
    /**
     * 税率
     */
    @ApiModelProperty("税率，税率新增修改必填")
    @NotNull(groups = {BDTaxRateGroup.class}, message = "{NotNull.SysBaseDataVo.taxRate}")
    @FieldName("税率")
    private BigDecimal taxRate;
    /**
     * 航线
     */
    @ApiModelProperty("航线")
    private String airLine;
    /**
     * 国家id
     */
    @ApiModelProperty("国家id")
    private Long countryId;

    @ApiModelProperty("国家名称")
    private String countryName;
    /**
     * 基础资料类型
     */
    @ApiModelProperty("基础资料类型")
    @NotBlank(message = "{NotBlank.SysBaseDataVo.baseDataType}")
    private String baseDataType;
    private Boolean isBuildIn;

    @ApiModelProperty("缩写")
    private String abbreviation;

    @ApiModelProperty("应用单据")
    private String useBill;
}

