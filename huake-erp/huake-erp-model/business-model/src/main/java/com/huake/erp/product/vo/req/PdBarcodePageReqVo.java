package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 产品条码分页请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePageReqVo")
public class PdBarcodePageReqVo extends PageVO {

    @NotNull
    @ApiModelProperty(value = "SKU ID", required = true)
    private Long skuPdId;

    @ApiModelProperty(value = "来源筛选列表：1 厂家条码，2 系统生成")
    private List<Integer> sourceTypes;

    @ApiModelProperty(value = "状态筛选列表：0 启用，1 停用")
    private List<Integer> statuses;

    @ApiModelProperty(value = "主条码过滤：false 非主条码，true 主条码")
    private Boolean isPrimary;
}
