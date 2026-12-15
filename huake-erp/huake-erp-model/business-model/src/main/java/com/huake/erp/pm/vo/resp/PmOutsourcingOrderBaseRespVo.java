package com.huake.erp.pm.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.pm.entity.PmOutsourcingOrderFinance;
import com.huake.erp.pm.entity.PmOutsourcingOrderLogistics;
import com.huake.erp.pm.entity.PmOutsourcingOrderPayment;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrderTrade;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 委外订单详情返回数据
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Getter
@Setter
public class PmOutsourcingOrderBaseRespVo implements Serializable {

    @ApiModelProperty("委外订单")
    private PmOutsourcingOrderDetailRespVo order;

    @ApiModelProperty("委外订单产品信息")
    private List<PmOutsourcingOrderProduct> productList;

    @ApiModelProperty("委外订单物料信息")
    private List<PmOutsourcingOrderMaterialDetailRespVo> materialList;

    @ApiModelProperty("委外订单财务信息")
    private PmOutsourcingOrderFinance finance;

    @ApiModelProperty("委外订单-物流信息")
    private PmOutsourcingOrderLogistics logistics;

    @ApiModelProperty("委外订单-付款信息")
    private List<PmOutsourcingOrderPayment> paymentList;

    @ApiModelProperty("委外订单-释义信息")
    private BizOrderDefinition definition;

    @ApiModelProperty("委外订单-交易信息")
    private PmOutsourcingOrderTrade trade;

    @ApiModelProperty("委外订单-费用信息")
    private List<BizCost> costs;

    @ApiModelProperty("委外订单-附件列表")
    List<BizFileResp> attachments;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
