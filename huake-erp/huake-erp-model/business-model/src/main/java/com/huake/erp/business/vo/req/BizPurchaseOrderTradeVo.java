package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购订单相关交易信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单相关交易信息实体类（cu）")
public class BizPurchaseOrderTradeVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4467217025623648428L;

    @ApiModelProperty("订单条款id")
    private Long clauseId;

    @ApiModelProperty("订单条款名称")
    private String clauseName;

    @ApiModelProperty("订单条款内容")
    private String clauseContent;

    @ApiModelProperty("补充条款内容")
    private String replenishClauseContent;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;


}
