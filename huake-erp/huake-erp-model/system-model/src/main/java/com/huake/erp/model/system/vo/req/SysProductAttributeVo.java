package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.entity.SysProductAttributeParam;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 产品属性表(SysProductAttributeVo)新增更新实体类
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysProductAttributeVo", description = "产品属性表-新增更新实体类")
public class SysProductAttributeVo {
    /**
     * 产品属性id
     */
    @ApiModelProperty("产品属性id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysProductAttributeVo.attributeId}")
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
    @NotNull(message = "{NotNull.SysProductAttributeVo.productNameId}")
    private Long productNameId;
    /**
     * 产品型号
     */
    @ApiModelProperty("产品型号")
    private String productModel;
    /**
     * 产品属性名
     */
    @ApiModelProperty("产品中文规格")
    @NotBlank(message = "{NotBlank.SysProductAttributeVo.attributeName}")
    private String attributeName;
    /**
     * 产品属性英文名
     */
    @ApiModelProperty("产品英文规格")
    @NotBlank(message = "{NotBlank.SysProductAttributeVo.attributeNameEn}")
    private String attributeNameEn;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @Size(message = "{Size.SysProductAttributeVo.remarks}", max = 200)
    private String remarks;

//    @ApiModelProperty("单位是否必填 false 否 true 是")
//    private Boolean unitRequired;

//    @ApiModelProperty("产品属性单位名称集合")
//    private List<SysProductAttributeUnit> attributeUnitNameList;

    @ApiModelProperty("产品属性规格参数集合")
    private List<SysProductAttributeParam> attributeParamList;

}

