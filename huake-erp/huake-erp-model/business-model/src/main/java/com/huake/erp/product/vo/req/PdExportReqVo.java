package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 产品档案导出
 *
 * @author jiangzc
 * @since 2023-10-11
 */
@Getter
@Setter
@ApiModel(value = "PdExportReqVo", description = "产品导出筛选条件")
public class PdExportReqVo extends ProductPageSelVo {

    @ApiModelProperty(value = "选中的产品id列表")
    private List<Long> ids;
}
