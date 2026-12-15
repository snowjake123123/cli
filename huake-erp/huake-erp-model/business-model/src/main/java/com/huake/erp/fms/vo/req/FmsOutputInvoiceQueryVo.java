package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 销项发票列表查询入参
 *
 * @author jiangzc
 * @since 2023-06-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销项发票列表查询入参")
public class FmsOutputInvoiceQueryVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -8066608272467683693L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据类型")
    private List<Integer> saleOrderTypeList;

    @ApiModelProperty(value = "单据状态")
    private List<Integer> saleOrderStatusList;

    @ApiModelProperty(value = "制单人id")
    private List<Long> creators;

    @ApiModelProperty(value = "客户id")
    private List<Long> customerIds;

    @ApiModelProperty(value = "订单币别")
    private List<String> currencyIds;

    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatus;

    @ApiModelProperty("开票人")
    private List<Long> invoiceByIds;

    @ApiModelProperty(value = "开票状态: 0 未开票 1 部分开票 2 已开票")
    private List<Integer> invoiceStatus;
}
