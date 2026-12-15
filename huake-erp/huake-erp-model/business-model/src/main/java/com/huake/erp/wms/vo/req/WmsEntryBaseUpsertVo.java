package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 入库单
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Setter
@Getter
@ToString
public class WmsEntryBaseUpsertVo {

    @ApiModelProperty("入库单基本信息")
    @NotNull(message = "{NotNull.WmsEntryBaseUpsertVo.wmsEntryBase}")
    @Valid
    private WmsEntryBase wmsEntryBase;

    @ApiModelProperty("产品信息")
    @Valid
    private List<WmsEntryProduct> products;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
