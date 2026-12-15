package com.huake.erp.pm.vo.req;

import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderFinance;
import com.huake.erp.pm.entity.PmOutsourcingOrderLogistics;
import com.huake.erp.pm.entity.PmOutsourcingOrderPayment;
import com.huake.erp.pm.entity.PmOutsourcingOrderTrade;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 委外订单新增/修改实体类
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Getter
@Setter
public class PmOutsourcingOrderUpsertVo implements Serializable {

    @ApiModelProperty("委外订单")
    @NotNull(message = "{NotNull.PmOutsourcingOrderUpsertVo.order}")
    @Valid
    private PmOutsourcingOrder order;

    @ApiModelProperty("委外订单-产品信息")
    private List<PmOutsourcingOrderProductUpsertVo> orderProductList;

    @ApiModelProperty("委外订单-物料信息")
    @Valid
    private List<PmOutsourcingOrderMaterialUpsertVo> orderMaterialList;

    @ApiModelProperty("委外订单-物流信息")
    private PmOutsourcingOrderLogistics logistics;

    @ApiModelProperty("委外订单-交易信息")
    private PmOutsourcingOrderTrade trade;

    @ApiModelProperty("委外订单-财务信息")
    private PmOutsourcingOrderFinance finance;

    @ApiModelProperty("委外订单-付款计划")
    private List<PmOutsourcingOrderPayment> paymentList;

    @ApiModelProperty("委外订单-释义信息")
    private BizOrderDefinition definition;

    @ApiModelProperty("委外订单-费用信息")
    private BizCostManageVo cost;

    @ApiModelProperty("附件列表")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels;

}
