package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售退货源出库产品响应。
 *
 * @author kimi
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizSaleReturnSourceProductResp", description = "销售退货源出库产品")
public class BizSaleReturnSourceProductResp extends BizCommonSkuSnapshotVo {

    @ApiModelProperty("销售发货单ID")
    private Long invoiceId;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("实际发货数量")
    private BigDecimal sentCount;

    @ApiModelProperty("历史已退数量")
    private BigDecimal returnedCount;

    @ApiModelProperty("本次退货数量")
    private BigDecimal returnsCount;

    @ApiModelProperty("保质期单位")
    private String sellDateUnitName;

    @ApiModelProperty("保质期")
    private Integer sellByDate;

    @ApiModelProperty("出库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date outboundDate;

    @ApiModelProperty("质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty("出库单编号")
    private String outboundCode;
}
