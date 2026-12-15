package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.vo.req.BizFactoryInvoiceUpdateParcelGroup;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 工厂发货单详情返回对象
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Getter
@Setter
@ToString
@ApiModel("工厂发货单详情返回对象")
public class BizFactoryInvoiceOrderDetailVo {

    @ApiModelProperty("工厂发货单信息")
    private BizFactoryInvoiceOrder factoryInvoiceOrder;
    /**
     * 产品信息
     */
    @ApiModelProperty("产品信息")
    private List<BizFactoryInvoiceProduct> orderProducts;

    @ApiModelProperty("运输方案")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("包裹信息列表")
    private List<BizFactoryInvoiceUpdateParcelGroup> parcels;

    @ApiModelProperty(value = "唛头信息")
    private BizExportMark mark;

    @ApiModelProperty("工厂发货单-附件列表")
    List<BizFileResp> attachments;
}
