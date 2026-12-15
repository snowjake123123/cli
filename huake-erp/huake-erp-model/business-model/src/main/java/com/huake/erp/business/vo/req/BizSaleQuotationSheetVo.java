package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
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
 * 销售报价单信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单信息实体类（cu）")
public class BizSaleQuotationSheetVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5119015952894170030L;

    @ApiModelProperty("销售报价单基本信息实体类")
    @Valid
    private BizSaleQuotationSheetBaseVo quotationSheetBaseVo;

    @ApiModelProperty("销售报价单产品信息实体类")
    @Valid
    private List<BizSaleQuotationProduct> quotationProducts;

    @ApiModelProperty("销售报价单费用信息实体类")
    @Valid
    private List<BizSaleQuotationExpense> quotationExpenses;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;


    @ApiModelProperty("销售报价单财务信息")
    @Valid
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizSaleQuotationSheetVo.finance}")
    private BizSaleQuotationFinance finance;

    @ApiModelProperty("销售报价单产品信息")
    private List<BizGenerateInquiryQuotationVo> inquiryQuotationVos;

}
