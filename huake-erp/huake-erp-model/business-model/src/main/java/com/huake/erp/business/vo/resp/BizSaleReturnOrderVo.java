package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.vo.req.BizSaleReturnSpuItemReq;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售退货单-详情数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizSaleReturnOrderVo", description = "销售退货单-详情数据")
public class BizSaleReturnOrderVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "销售退货单-信息")
    private BizSaleReturnOrder base;

    @ApiModelProperty(value = "销售退货单-SPU产品信息（保存入参）")
    private List<BizSaleReturnSpuItemReq> spuItemList;

    @ApiModelProperty(value = "销售退货单-SPU产品信息（详情出参）")
    private List<BizSaleReturnProductSpuRespVo> spuProductList;

    @ApiModelProperty(value = "附件信息 - 保存入参")
    private List<BizFileReq> fileReq;

    @ApiModelProperty(value = "附件信息 - 详情出参")
    private List<BizFileResp> files;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}

