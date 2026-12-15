package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 产品分类列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-26
 */
@Getter
@Setter
@ToString
@ApiModel("产品分类列表响应实体类")
public class ProductCategoryRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6741488198582718421L;

    private List<ProductCategoryVo> records;

    private long total;

    private long size;

    private long current;

    @ApiModelProperty("创建人集合")
    private Map<String, String> createByMap;

    public ProductCategoryRespVo(List<ProductCategoryVo> records,
                                 long total, long size, long current, Map<String, String> createByMap) {
        this.records = records;
        this.total = total;
        this.size = size;
        this.current = current;
        this.createByMap = createByMap;
    }

}
