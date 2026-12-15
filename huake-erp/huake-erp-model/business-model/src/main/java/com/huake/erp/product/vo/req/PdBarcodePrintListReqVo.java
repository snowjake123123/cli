package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.util.List;

/**
 * 产品条码打印列表请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePrintListReqVo")
public class PdBarcodePrintListReqVo extends PageVO {

    @Size(max = 200)
    @ApiModelProperty(value = "产品ID列表，与SKU产品ID列表二选一")
    private List<Long> spuIds;

    @Size(max = 200)
    @ApiModelProperty(value = "SKU产品ID列表，与产品ID列表二选一")
    private List<Long> skuPdIds;
}
