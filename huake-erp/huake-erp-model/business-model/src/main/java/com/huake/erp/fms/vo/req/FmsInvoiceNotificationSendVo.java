package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-09-07
 */

@Getter
@Setter
@ApiModel(description = "发票通知发送请求参数")
public class FmsInvoiceNotificationSendVo {

    @ApiModelProperty(value = "单据主键invoiceId", required = true)
    private Long invoiceId;

    @ApiModelProperty("发送日期")
    private Date sendDate;

    @ApiModelProperty("收件人邮箱列表")
    private List<String> consigneeEmailList;

}
