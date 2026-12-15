package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Getter
@Setter
public class WmsOtherInOrderVo extends PrintModel {
    @Valid
    @NotNull(message = "{NotNull.WmsOtherVo.otherBase}")
    private WmsOtherInOrder otherBase;

    @Valid
    @NotEmpty(message = "{NotEmpty.WmsOtherVo.products}")
    @ApiModelProperty("其它入库产品")
    private List<WmsOtherInProduct> products;
}
