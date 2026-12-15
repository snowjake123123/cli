package com.huake.erp.product.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 主营行业下拉列表返回数据
 *
 * @author jiangzc
 * @since 2023-02-14
 */

@Setter
@Getter
@ToString
@ApiModel(value = "ProductIndustryDownListVo", description = "主营行业下拉列表返回数据")
public class ProductIndustryDownListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3949930286476770008L;

    @TableId(value = "industry_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主营行业id")
    private Long industryId;

    @ApiModelProperty(name = "主营行业编码")
    private String industryCode;

    @ApiModelProperty(name = "主营行业版本号")
    private String industryVersion;

    @ApiModelProperty(name = "行业名称")
    private String name;

    @ApiModelProperty(name = "品牌Id")
    private Long brandId;
    
    @ApiModelProperty(name = "品牌名称")
    private String brandName;
}
