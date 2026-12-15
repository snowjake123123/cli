package com.huake.erp.report.vo.resp.sale;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售报价分析表-报价明细数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价分析表-报价明细数据响应实体类")
public class BizSalesQuotationAnalysisDetailRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -834915682410483904L;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("报价人")
    private String creatorName;

    @ApiModelProperty("单据类型")
    private Integer quotationType;

    @ApiModelProperty("单据数量")
    private Long orderCount;

    @ApiModelProperty("客户数量")
    private Long crmCount;

    @ApiModelProperty("国家")
    private Long countryCount;

    @ApiModelProperty("报价转化率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quotationConversionRate;

    @ApiModelProperty("报价总额")
    private BigDecimal quotationTotal;

    @ApiModelProperty("实际成交额")
    private BigDecimal actualDealTotal;

}
