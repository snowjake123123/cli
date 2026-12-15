package com.huake.erp.model.system.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.vo.BaseVo;
import com.huake.erp.model.system.entity.SysProductAttributeParam;
import com.huake.erp.model.system.entity.SysProductAttributeUnit;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 产品属性表(SysProductAttributePageVo)详情类
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysProductAttributePageVo", description = "产品属性表-详情类")
public class SysProductAttributePageVo extends BaseVo {
    /**
     * 产品属性id
     */
    @ApiModelProperty("产品属性id")
    private Long attributeId;
    /**
     * 产品属性编码
     */
    @ApiModelProperty("产品属性编码")
    private String attributeCode;
    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id")
    private Long productNameId;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String productName;
    /**
     * 产品型号
     */
    @ApiModelProperty("产品型号")
    private String productModel;
    /**
     * 产品属性名
     */
    @ApiModelProperty("产品属性名")
    private String attributeName;
    /**
     * 产品属性英文名
     */
    @ApiModelProperty("产品属性英文名")
    private String attributeNameEn;
    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer attributeStatus;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("单位是否必填(添加产品时选项)")
    @TableField("is_unit_required")
    private Boolean unitRequired;

    @ApiModelProperty("产品属性单位列表")
    private List<SysProductAttributeUnit> attributeUnitList;

    @ApiModelProperty("产品规格属性枚举列表")
    private List<SysProductAttributeParam> attributeParamList;

}

