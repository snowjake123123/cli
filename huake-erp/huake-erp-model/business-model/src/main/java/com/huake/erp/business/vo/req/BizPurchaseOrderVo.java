package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.base.model.ValidModel;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;


/**
 * 采购订单信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单信息实体类")
public class BizPurchaseOrderVo extends ValidModel implements Serializable {
    @Serial
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty("是否为暂存")
    private Boolean isTemp = Boolean.TRUE;

    @Valid
    @ApiModelProperty("采购订单基础信息实体类")
    private BizPurchaseOrderBaseVo purchaseBaseVo;

    @ApiModelProperty("子单id")
    private List<Long> subIds;

    @ApiModelProperty("采购订单相关产品信息")
    @NotEmpty(message = "{NotEmpty.BizPurchaseOrderVo.purchaseProductList}", groups = {SubmitGroup.class})
    private List<@Valid BizPurchaseOrderProduct> purchaseProductList;

    @ApiModelProperty("采购订单相关费用信息")
    private BizCostManageVo costManageVo;

    @ApiModelProperty("采购订单相关交易信息")
    private BizPurchaseOrderTradeVo purchaseTradeVo;

    @ApiModelProperty("采购订单相关财务信息")
    private BizPurchaseOrderFinanceVo purchaseFinanceVo;

    @ApiModelProperty("采购订单相关付款计划")
    private List<BizPurchaseOrderPayment> purchasePaymentList;

    @ApiModelProperty("采购订单相关物流信息")
    private BizPurchaseOrderLogisticsVo purchaseLogisticsVo;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
