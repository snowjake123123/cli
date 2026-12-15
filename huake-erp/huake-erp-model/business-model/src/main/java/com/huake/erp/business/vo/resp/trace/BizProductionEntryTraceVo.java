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
 * 生产任务单-入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizProductionEntryTraceVo", description = "生产入库单跟踪vo")
public class BizProductionEntryTraceVo extends BizProductEntryTraceCommonVo {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;

    @ApiModelProperty("生产任务单-id")
    private Long id;

    @ApiModelProperty("生产任务单-订单编号")
    private String orderCode;

    @ApiModelProperty(value = "生产任务单-单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    @ApiModelProperty("生产任务单-单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    @ApiModelProperty("生产任务单-制单人姓名")
    private String createName;

    @ApiModelProperty("生产任务单-生产数量")
    private BigDecimal productionNum;

    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}

