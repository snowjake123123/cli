package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 盘点单盈亏处理响应Vo
 *
 * @author kimi
 * @since 2023-05-24
 **/
@Setter
@Getter
public class WmsProfitLossRespVo {
    @ApiModelProperty("盘盈入库响应")
    private List<WmsOtherInOrder> profitList;

    @ApiModelProperty("盘亏出库响应")
    private List<WmsOtherOutOrder> lossList;
    protected long total;
    protected long size;
    protected long current;
}
