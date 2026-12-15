package com.huake.erp.wms.vo.resp;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 物流结算单详情
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsSettlementDetailVo", description = "物流结算单详情")
public class WmsSettlementDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6325092366809590614L;

    @ApiModelProperty(value = "基本信息")
    private WmsSettlementBase base;

    @ApiModelProperty(value = "关联订单")
    private List<WmsSettlementRelateOrders> relateOrders;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileReq;
}


