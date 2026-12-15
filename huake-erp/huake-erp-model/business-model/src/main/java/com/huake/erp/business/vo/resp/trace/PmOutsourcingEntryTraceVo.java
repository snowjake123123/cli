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
 * 委外订单-入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PmOutsourcingEntryTraceVo", description = "委外订单跟踪vo")
public class PmOutsourcingEntryTraceVo extends BizProductEntryTraceCommonVo {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;

    @ApiModelProperty("委外订单-id")
    private Long orderId;

    @ApiModelProperty("委外订单-订单编号")
    private String orderCode;

    @ApiModelProperty(value = "委外订单-单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    @ApiModelProperty("委外订单-单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("委外订单-制单人姓名")
    private String createName;

    @ApiModelProperty("委外订单-生产数量")
    private BigDecimal productionNum;

    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}

