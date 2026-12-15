package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.business.entity.BizOrderLetterCredit;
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
 * 出口订单-根据id获取详细信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("出口订单详细信息")
public class BizExportOrderDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -4205746721352679944L;
    /**
     * 出口订单-基础信息
     */
    @ApiModelProperty("出口订单-基础信息")
    private BizExportOrderVo base;

    /**
     * 出口订单-产品信息
     */
    @ApiModelProperty("出口订单-产品信息")
    private List<BizExportOrderProductDetailRespVo> products;

    /**
     * 出口订单-费用信息
     */
    @ApiModelProperty("出口订单-费用信息")
    private List<BizCost> costs;


    /**
     * 出口订单-交易信息
     */
    @ApiModelProperty("出口订单-交易信息")
    private BizExportOrderTrade trade;

    /**
     * 出口订单-财务信息
     */
    @ApiModelProperty("出口订单-财务信息")
    private BizExportOrderFinance finance;

    /**
     * 出口订单-运输方案
     */
    @ApiModelProperty("出口订单-收款计划")
    private List<BizExportOrderCollectionPlan> collectionPlans;

    /**
     * 出口订单-物流信息
     */
    @ApiModelProperty("出口订单-唛头信息")
    private BizExportMarkVo mark;

    /**
     * 出口订单-运输方案
     */
    @ApiModelProperty("出口订单-运输方案")
    private List<BizOrderTransPlanCard> transPlanCards;

    /**
     * 出口订单-信用信息
     */
    private BizOrderLetterCredit letterCredit;

    /**
     * 出口订单-译文信息
     */
    private BizOrderDefinition definition;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;

}
