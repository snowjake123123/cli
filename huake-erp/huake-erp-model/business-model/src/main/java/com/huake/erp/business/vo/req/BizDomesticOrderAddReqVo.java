package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.model.base.model.ValidModel;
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
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-03-06
 */
@Getter
@Setter
@ToString
@ApiModel("内销订单新增实体类")
public class BizDomesticOrderAddReqVo extends ValidModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 5640752048779701627L;

    @ApiModelProperty("是否为暂存")
    private Boolean isTemp = Boolean.TRUE;

    @ApiModelProperty(value = "基础信息")
    @Valid
    private BizDomesticOrderBaseAdd orderBase;

    @ApiModelProperty(value = "产品信息")
    @NotEmpty(message = "{NotEmpty.BizDomesticOrderAddReqVo.orderProducts}")
    @Valid
    private List<BizDomesticOrderProductAdd> orderProducts;

    @ApiModelProperty(value = "费用信息")
    @Valid
    private BizCostManageVo orderCosts;

    @ApiModelProperty(value = "交易信息")
    private BizDomesticOrderTradeAdd orderTrade;

    @ApiModelProperty(value = "财务信息")
    @Valid
    private BizDomesticOrderFinancialInfoAdd financialInfo;

    @ApiModelProperty(value = "收款计划")
    private List<BizDomesticOrderCollectionPlanAdd> collectionPlans;

    @ApiModelProperty(value = "唛头信息")
    private BizExportMark mark;

    @ApiModelProperty(value = "运输方案")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("销售报价单产品信息")
    private List<BizGenerateInquiryQuotationVo> inquiryQuotationVos;

}
