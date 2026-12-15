package com.huake.erp.product.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 产品基础信息新增vo
 *
 * @author heyangyang
 * @since 2023-02-06
 */

@Setter
@Getter
@ToString
@ApiModel(value = "ProductUpsertSimpleVo", description = "产品基础信息新增vo")
public class ProductUpsertSimpleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5578651566146935425L;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @Size(max = 512, message = "{Size.ProductUpsertSimpleVo.remark}")
    private String remark;

    /**
     * 产品修改数据Vo
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq = new ArrayList<>();

    @ApiModelProperty(value = "产品中文名称")
    @NotBlank(message = "{NotBlank.ProductUpsertSimpleVo.pdCnName}")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文规格")
    @Size(max = 3000, message = "{Size.ProductUpsertSimpleVo.specsCnName}")
    @NotBlank(message = "{NotBlank.ProductUpsertSimpleVo.specsCnName}")
    private String specsCnName;

    @ApiModelProperty(value = "产品中文型号")
    @Size(max = 255, message = "{Size.ProductUpsertSimpleVo.pdCnModel}")
    @NotBlank(message = "{NotBlank.ProductUpsertSimpleVo.pdCnModel}")
    private String pdCnModel;

    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "产品分类ID")
    private List<Long> categoryIds;
}
