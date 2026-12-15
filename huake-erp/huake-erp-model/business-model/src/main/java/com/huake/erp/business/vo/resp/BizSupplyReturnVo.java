package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 采购/生产退货单-详情数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizSupplyReturnVo", description = "采购/生产退货单-详情数据")
public class BizSupplyReturnVo implements Serializable {
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "退货单-信息")
    private BizSupplyReturn base;

    @ApiModelProperty(value = "退货单-产品信息")
    private List<BizSupplyReturnProduct> productList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}

