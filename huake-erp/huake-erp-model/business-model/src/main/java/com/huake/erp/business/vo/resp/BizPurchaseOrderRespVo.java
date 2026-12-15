package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 采购订单详情信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-17
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单信息响应实体类")
public class BizPurchaseOrderRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3792069368816846690L;

    @ApiModelProperty("采购订单基本信息")
    private BizPurchaseOrderBase orderBase;

    @ApiModelProperty("采购订单子单信息")
    private List<BizPurchaseOrderBase> subOrderBase;

    @ApiModelProperty("采购订单相关产品信息响应对象")
    private List<BizPurchaseOrderProduct> orderProducts;

    @ApiModelProperty("采购订单相关费用信息")
    private List<BizCost> bizCosts = new ArrayList<>();

    @ApiModelProperty("采购订单相关交易信息")
    private BizPurchaseOrderTrade orderTrades;

    @ApiModelProperty("采购订单相关财务信息")
    private BizPurchaseOrderFinance orderFinance;

    @ApiModelProperty("采购订单相关付款计划")
    private List<BizPurchaseOrderPayment> orderPayments = new ArrayList<>();

    @ApiModelProperty("采购订单相关物流信息")
    private BizPurchaseOrderLogistics orderLogistics;

    @ApiModelProperty("采购订单相关附件")
    private List<BizFileResp> fileResps = new ArrayList<>();

    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();

}
