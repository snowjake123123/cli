package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 内销订单详情返回对象
 *
 * @author jiangzc
 * @since 2023-03-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单详情返回对象")
public class BizDomesticOrderDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -6691686557244031041L;

    @ApiModelProperty(value = "基础信息")
    private BizDomesticOrderBaseDetailRespVo orderBase;

    @ApiModelProperty(value = "产品信息")
    private List<BizDomesticOrderProductDetailRespVo> orderProducts;

    @ApiModelProperty(value = "费用信息")
    private List<BizCost> orderCosts;

    @ApiModelProperty(value = "交易信息")
    private BizDomesticOrderTrade orderTrade;

    @ApiModelProperty(value = "财务信息")
    private BizDomesticOrderFinancialInfo financialInfo;

    @ApiModelProperty(value = "收款计划")
    private List<BizDomesticOrderCollectionPlan> collectionPlans;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo mark;

    @ApiModelProperty("运输方案")
    private List<BizOrderTransPlanCard> transPlanCards;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;
}
