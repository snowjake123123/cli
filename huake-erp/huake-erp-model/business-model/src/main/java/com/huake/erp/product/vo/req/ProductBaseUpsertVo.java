package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 产品基础数据新增/修改
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductBaseUpsertVo", description = "产品基础数据新增/修改")
public class ProductBaseUpsertVo implements Serializable {
    /**
     * 主键id
     */
    @NotNull(message = "{NotNull.ProductBaseUpsertVo.pdId}", groups = {UpdateGroup.class})
    @ApiModelProperty(value = "产品主键 新增为空 更新时为必填项")
    private Long pdId;

    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称")
    @Size(max = 50, message = "{Size.ProductBaseUpsertVo.pdCnName}")
    @NotBlank(message = "{NotBlank.ProductBaseUpsertVo.pdCnName}")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称")
    @Size(max = 100, message = "{Size.ProductBaseUpsertVo.pdEnName}")
    @NotBlank(message = "{NotBlank.ProductBaseUpsertVo.pdEnName}")
    private String pdEnName;

    /**
     * 产品中文规格
     */
    @ApiModelProperty(value = "产品中文规格")
    @Size(max = 3000, message = "{Size.ProductBaseUpsertVo.specsCnName}")
    private String specsCnName;

    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    @Size(max = 3000, message = "{Size.ProductBaseUpsertVo.specsEnName}")
    private String specsEnName;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    @Size(max = 64, message = "{Size.ProductBaseUpsertVo.pdCode}")
    private String pdCode;

    /**
     * 产品中文型号
     */
    @ApiModelProperty(value = "产品中文型号")
    @Size(max = 255, message = "{Size.ProductBaseUpsertVo.pdCnModel}")
    private String pdCnModel;

    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    @Size(max = 255, message = "{Size.ProductBaseUpsertVo.pdEnModel}")
    private String pdEnModel;

    /**
     * 品牌id
     */
    @ApiModelProperty(value = "品牌id")
    private Long brandId;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @Size(max = 500, message = "{Size.ProductBaseUpsertVo.remarks}")
    private String remarks;

    /**
     * 产品分类id
     */
    @ApiModelProperty(value = "产品分类id集合")
    @Size(min = 1, message = "{Size.ProductBaseUpsertVo.categoryIds}")
    private List<Long> categoryIds;


    /**
     * 产品类型 0:在售 1:下架 2:回收站
     */
    @ApiModelProperty(value = "产品类型 0:在售 1:下架")
    @Range(min = 0, max = 1, message = "{Range.ProductBaseUpsertVo.pdType}")
    private Integer pdType;

    @ApiModelProperty("档案完善率")
    private String perfectionRate;

}
