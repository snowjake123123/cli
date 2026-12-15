package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Getter
@Setter
public class WmsOtherOutOrderVo extends PrintModel {
    @Valid
    @NotNull(message = "{NotNull.WmsOtherVo.otherBase}")
    private WmsOtherOutOrder otherBase;

    @Valid
    @NotEmpty(message = "{NotEmpty.WmsOtherVo.products}")
    @ApiModelProperty("其它出库产品")
    private List<WmsOtherOutProduct> products;
}
