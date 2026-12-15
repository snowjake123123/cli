package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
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
 * 销售报价单详情相应类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售报价单详情相应类")
public class BizSaleQuotationSheetRespVo extends PrintModel {
    @Serial
    private static final long serialVersionUID = -7519610124980517156L;

    /**
     * 销售报价单基本信息实体类
     */
    @ApiModelProperty("销售报价单基本信息实体类")
    private BizSaleQuotationSheetBase quotationSheetBase;
    /**
     * 销售报价单产品信息实体类
     */
    @ApiModelProperty("销售报价单产品信息实体类")
    private List<BizSaleQuotationProductDetailRespVo> quotationProducts;
    /**
     * 销售报价单费用信息实体类
     */
    @ApiModelProperty("销售报价单费用信息实体类")
    private List<BizSaleQuotationExpense> quotationExpenses;
    /**
     * 销售报价单附件信息实体类
     */
    @ApiModelProperty("销售报价单附件信息实体类")
    private List<BizFileResp> quotationAttachments;

    @ApiModelProperty("销售报价单财务信息")
    private BizSaleQuotationFinance finance;

}
