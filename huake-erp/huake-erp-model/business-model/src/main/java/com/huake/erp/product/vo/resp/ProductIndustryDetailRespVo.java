package com.huake.erp.product.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.ProductMainIndustry;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 主营行业详情返回数据
 *
 * @author jiangzc
 * @since 2023-02-14
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductIndustryDetailRespVo", description = "主营行业详情返回数据")
public class ProductIndustryDetailRespVo extends ProductMainIndustry {

    @Serial
    private static final long serialVersionUID = -4096779683556848181L;

    @ApiModelProperty(value = "行业分类")
    private List<Long> categoryIds;


    @ApiModelProperty(name = "行业简介")
    private String introduction;

    @ApiModelProperty(name = "应用方案名称")
    private String applicationScheme;

    @ApiModelProperty(name = "应用方案英文名称")
    private String enApplicationScheme;

    @ApiModelProperty(name = "创建人名称")
    private String createName;

    /**
     * 文件详情信息
     */
    @ApiModelProperty("文件详情信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;
    
    @ApiModelProperty(name = "品牌名称")
    private String brandName;
}
