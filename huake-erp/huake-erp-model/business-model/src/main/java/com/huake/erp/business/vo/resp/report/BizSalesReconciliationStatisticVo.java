package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售对账统计汇总
 *
 * @author jiangzc
 * @since 2025-04-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizSalesReconciliationStatisticVo", description = "销售对账统计汇总")
public class BizSalesReconciliationStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7619249153394351942L;

    /**
     * 销售总额（组织本位币）。
     */
    @ApiModelProperty(value = "销售总额（组织本位币）")
    private BigDecimal totalSalesAmount = BigDecimal.ZERO;

    /**
     * 已收款总额（组织本位币）。
     */
    @ApiModelProperty("已收款总额（组织本位币）")
    private BigDecimal totalReceivedAmount = BigDecimal.ZERO;

    /**
     * 待收款总额（组织本位币）。
     */
    @ApiModelProperty("待收款总额（组织本位币）")
    private BigDecimal totalUnReceivedAmount = BigDecimal.ZERO;

    /**
     * 已开票总额（组织本位币）。
     */
    @ApiModelProperty("已开票总额（组织本位币）")
    private BigDecimal totalWrittenOffAmount = BigDecimal.ZERO;

    /**
     * 待开票总额（组织本位币）。
     */
    @ApiModelProperty(value = "待开票总额（组织本位币）")
    private BigDecimal totalUnWrittenOffAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "数据更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date latestUpdateTime;

}
