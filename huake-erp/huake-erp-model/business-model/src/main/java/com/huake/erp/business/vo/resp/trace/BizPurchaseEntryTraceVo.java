package com.huake.erp.business.vo.resp.trace;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 采购入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPurchaseEntryTraceVo", description = "采购入库单跟踪vo")
public class BizPurchaseEntryTraceVo extends BizProductEntryTraceCommonVo {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;

    /**
     * -----------------采购单信息--------------------
     */
    @ApiModelProperty("采购单-id")
    private Long orderId;

    @ApiModelProperty("采购单-单据编号")
    private String orderCode;

    @ApiModelProperty("采购单-单据状态 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    private String orderStatus;

    @ApiModelProperty("采购单-单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("采购单-制单人姓名")
    private String createName;

    @ApiModelProperty("采购单-采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty("采购单-交货周期(天)")
    private Integer deliveryCycle;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}

