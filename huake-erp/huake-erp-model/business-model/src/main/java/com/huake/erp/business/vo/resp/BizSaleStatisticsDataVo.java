package com.huake.erp.business.vo.resp;

import com.huake.erp.business.vo.resp.report.BizBatchCurrencySubmitVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 单据数据获取
 *
 * @author heyangyang
 * @since 2024-11-26
 */
@Getter
@Setter
public class BizSaleStatisticsDataVo extends BizBatchCurrencySubmitVo implements Serializable {

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("所属部门")
    private String deptName;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("总金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyOrderAmount;

}
