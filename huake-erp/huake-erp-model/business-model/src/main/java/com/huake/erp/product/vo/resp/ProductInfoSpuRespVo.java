package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdInfoSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 产品返回基础信息
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductInfoBaseVo", description = "产品信息基础信息返回")
public class ProductInfoSpuRespVo extends PdInfoSpu {

    @Serial
    private static final long serialVersionUID = 4507632674705057696L;

    /**
     * 产品所属分类
     */
    @ApiModelProperty(value = "产品分类")
    private List<Long> categoryIds;
    /**
     * 产品所属分类
     */
    @ApiModelProperty(value = "产品分类")
    private String categoryName;

    /**
     * 创建人姓名
     */
    @ApiModelProperty(value = "创建人姓名")
    private String createName;


    @ApiModelProperty(value = "是否被引用")
    private Boolean isCitations;

    @ApiModelProperty(value = "品牌名称")
    private String brandNameCn;

}
