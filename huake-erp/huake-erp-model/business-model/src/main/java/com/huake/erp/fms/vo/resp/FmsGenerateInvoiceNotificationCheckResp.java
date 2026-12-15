package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 进项发票生成开票通知单前置校验结果
 * 前端按以下顺序处理：供货商不一致/开票信息不一致阻断提示；报关状态不一致弹二次确认框，确认后生成接口传 ignoreDeclareCustomsInconsistent=true
 *
 * @author jiangzc
 * @since 2026-11-02
 */
@Getter
@Setter
@ApiModel("进项发票生成开票通知单前置校验结果")
public class FmsGenerateInvoiceNotificationCheckResp implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("关联销售订单报关状态是否一致；false 时前端弹二次确认框")
    private Boolean declareCustomsConsistent;

    @ApiModelProperty("供货商是否一致；false 时前端阻断提示：所选进项发票供货商不一致，无法合并生成开票通知！")
    private Boolean supplierConsistent;

    @ApiModelProperty("开票信息是否一致；false 时前端阻断提示：所选进项发票开票信息不一致，无法合并生成开票通知！")
    private Boolean invoiceInfoConsistent;
}
