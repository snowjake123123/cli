package com.huake.erp.product.vo.resp;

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
 * 主营行业列表返回数据
 *
 * @author jiangzc
 * @since 2023-02-14
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductIndustryPageRespVo", description = "主营行业列表返回数据")
public class ProductIndustryPageRespVo extends ProductMainIndustry {

    @Serial
    private static final long serialVersionUID = 3949930286476770008L;

    @ApiModelProperty(name = "中文应用方案关联文件id")
    private Long fileId;

    @ApiModelProperty(name = "英文应用方案关联文件id")
    private Long enFileId;

    @ApiModelProperty(name = "应用方案名称")
    private String applicationScheme;

    @ApiModelProperty(name = "应用方案英文名称")
    private String enApplicationScheme;

    @ApiModelProperty("附件大小")
    private String fileSize;

    @ApiModelProperty("引文附件大小")
    private String enFileSize;

    @ApiModelProperty(name = "中文应用方案附件地址")
    private String filePath;

    @ApiModelProperty(name = "英文应用方案附件地址")
    private String enFilePath;

    @ApiModelProperty(name = "中文文件名")
    private String fileRealName;

    @ApiModelProperty(name = "英文文件名")
    private String enFileRealName;

    @ApiModelProperty(name = "中文应用方案附件格式")
    private String fileExt;

    @ApiModelProperty(name = "英文应用方案附件格式")
    private String enFileExt;

    @ApiModelProperty(value = "行业分类")
    private List<Long> categoryIds;

    @ApiModelProperty(value = "行业分类名称")
    private List<String> categoryNames;

    @ApiModelProperty(name = "关联产品数")
    private Integer relatedProductNum;

    @ApiModelProperty(name = "关联客户数")
    private Integer relatedConsumerNum;

    @ApiModelProperty(name = "关联供应商数")
    private Integer relatedSupplierNum;

    @ApiModelProperty(name = "创建人名称")
    private String createName;

    @ApiModelProperty(name = "是否可用")
    private String enabledDisabledName;
    
    @ApiModelProperty(name = "品牌名称")
    private String brandName;
}
