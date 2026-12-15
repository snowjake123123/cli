package com.huake.erp.fms.vo.resp;


import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.fms.entity.FmsForeignExchangeToBillRelate;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;


/**
 * 收款认领单详情响应Vo
 *
 * @author kimi
 * @since 2023-05-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionClaimDetailVo", description = "收款认领单详情响应Vo")
public class FmsForeignExchangeToBillDetailVo {
    @ApiModelProperty("基础信息")
    private FmsForeignExchangeToBill collectionClaim;

    @ApiModelProperty("关联订单")
    private List<FmsForeignExchangeToBillRelate> relatedList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;
}
