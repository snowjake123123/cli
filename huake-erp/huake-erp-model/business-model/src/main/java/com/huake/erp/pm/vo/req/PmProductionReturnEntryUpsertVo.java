package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 生产退料入库单新增/修改参数
 *
 * @author xiaokang
 * @since 2025-07-18
 */
@Setter
@Getter
@ToString
public class PmProductionReturnEntryUpsertVo {

    @ApiModelProperty("退料入库单基本信息")
    @NotNull(message = "{NotNull.PmProductionReturnEntryUpsertVo.entry}")
    @Valid
    private PmProductionReturnEntry entry;

    @ApiModelProperty("退料入库单产品信息")
    @Valid
    private List<PmProductionReturnEntryProduct> products;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
