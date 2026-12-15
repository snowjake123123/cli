package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 产品上下架以及回收
 *
 * @author kimi
 * @since 2023-02-28
 **/
@Getter
@Setter
@ApiModel(value = "PdSaleAndForbid", description = "产品上下架以及回收")
public class PdSaleAndForbid {
    private List<Long> ids;
    private ProductEditDataVo editDataVo;
}
