package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 退货入库单
 *
 * @author kimi
 * @since 2025-10-11
 **/
@Setter
@Getter
@ToString
public class WmsSaleReturnEntryUpsertVo {

    @ApiModelProperty("退货入库单基本信息")
    @NotNull(message = "退货入库单基本信息不能为空")
    @Valid
    private WmsSaleReturnEntry entry;

    @ApiModelProperty("产品信息")
    @Valid
    private List<WmsSaleReturnEntryProduct> products;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
