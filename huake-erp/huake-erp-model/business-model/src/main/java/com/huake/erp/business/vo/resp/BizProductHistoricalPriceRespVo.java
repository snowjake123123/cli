package com.huake.erp.business.vo.resp;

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
 * 报价单相关产品历史价格列表响应类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-10
 */
@Getter
@Setter
@ToString
@ApiModel("报价单相关产品历史价格列表响应类")
public class BizProductHistoricalPriceRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5874416982452029833L;

    @ApiModelProperty("单据id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    @ApiModelProperty("单据类型")
    private Integer orderType;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("数量")
    private String pdNum;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("单价")
    private String unitPrice;

    @ApiModelProperty("产品金额合计")
    private String totalProductAmount;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("本位币总额")
    private String totalBaseCurrencyAmount;

    @ApiModelProperty("提交时间")
    private Date submitDate;

}
