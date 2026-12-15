package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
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
public class PmProductionEntryUpsertVo {

    @ApiModelProperty("入库单基本信息")
    @NotNull(message = "{NotNull.PmProductionEntryUpsertVo.entry}")
    @Valid
    private PmProductionEntry entry;

    @ApiModelProperty("产品信息")
    @Valid
    private List<PmProductionEntryProduct> products;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
