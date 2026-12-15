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
 * 进项发票列表查询入参
 * 关键字支持：单据编号、业务伙伴、制单人、源单编号、销售订单编号、收票人
 *
 * @author jiangzc
 * @since 2023-06-30
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("进项发票列表查询入参")
public class FmsInputInvoiceQueryVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 7670381888213097955L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据类型（源单类型 BizSourceBillTypeEnum：3采购订单 24物流结算单 26付款申请单 44费用报销单 45差旅报销单）")
    private List<Integer> billTypeList;

    @ApiModelProperty(value = "单据状态（源单单据状态）")
    private List<Integer> billStatusList;

//    @ApiModelProperty(value = "付款状态：1 已付款 2 部分付款 3 未付款")
//    private List<Integer> paymentStatusList;

    @ApiModelProperty(value = "收票状态：1 未收票 2 部分收票 3 已收票")
    private List<Integer> invoiceStatusList;

    @ApiModelProperty("是否报关 -99 空，0 否， 1 是")
    private List<Integer> isDeclareCustomsList;

    @ApiModelProperty(value = "制单人id（源单制单人）动态漏斗")
    private List<Long> creators;

    @ApiModelProperty(value = "收票人id（进项发票创建人）动态漏斗，-99 代表空值")
    private List<Long> receiverIds;

    @ApiModelProperty(value = "收票人是否勾选了空值（-99），由服务端拆分后回填，前端无需传递")
    private Boolean receiverEmptySelected;

    @ApiModelProperty(value = "订单币别:动态漏斗")
    private List<String> currencyNames;

    @ApiModelProperty(value = "源单类型:动态漏斗")
    private List<Integer> sourceOrderTypes;
}
