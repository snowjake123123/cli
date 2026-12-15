package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.business.entity.BizOrderLetterCredit;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.model.base.model.ValidModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出口订单-新增/修改出口订单信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizExportOrderUpsertVo", description = "新增/修改出口订单信息")
public class BizExportOrderUpsertVo extends ValidModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 5209608045694991732L;

    @ApiModelProperty("是否为暂存")
    private Boolean isTemp = Boolean.FALSE;

    /**
     * 出口订单-基础信息
     */
    @ApiModelProperty("出口订单-基础信息")
    @Valid
    @NotNull(message = "{NotNull.BizExportOrderUpsertVo.base}")
    private BizExportOrderBase base;

    /**
     * 出口订单-产品信息
     */
    @ApiModelProperty("出口订单-产品信息")
    @Valid
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderUpsertVo.products}")
    private List<BizExportOrderProduct> products;

    /**
     * 出口订单-费用信息
     */
    @ApiModelProperty("出口订单-费用信息")
    private BizCostManageVo cost;


    /**
     * 出口订单-交易信息
     */
    @ApiModelProperty("出口订单-交易信息")
    @Valid
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderUpsertVo.trade}")
    private BizExportOrderTrade trade;

    /**
     * 出口订单-财务信息
     */
    @ApiModelProperty("出口订单-财务信息")
    @Valid
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderUpsertVo.finance}")
    private BizExportOrderFinance finance;

    @ApiModelProperty("出口订单-释义信息")
    private BizOrderDefinition definition;

    @ApiModelProperty("出口订单-信用证")
    private BizOrderLetterCredit letterCredit;

    /**
     * 出口订单-付款方式
     */
    @ApiModelProperty("出口订单-付款方式")
    @Valid
    private List<BizExportOrderCollectionPlan> collectionPlans;

    /**
     * 出口订单-唛头信息
     */
    @ApiModelProperty("出口订单-唛头信息")
    @Valid
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderUpsertVo.mark}")
    private BizExportMark mark;

    /**
     * 出口订单-运输方案
     */
    @ApiModelProperty("出口订单-运输方案")
    @Valid
    private BizOrderTransPlanCard transPlanCard;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;


    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("销售报价单产品信息")
    private List<BizGenerateInquiryQuotationVo> inquiryQuotationVos;

}
