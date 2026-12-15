package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 进项发票相关单据列表对应卡片信息查询入参
 * （对应销项 FmsOutputRelatedSaleCardQueryVo，收票场景业务伙伴为供货商）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票相关单据卡片查询入参")
public class FmsInputRelatedSaleCardQueryVo implements Serializable {

    @ApiModelProperty("业务伙伴id（供货商）")
    private Long businessPartnerId;

    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty("开户行名称")
    private String depositBankName;

    @ApiModelProperty("开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("选中的进项发票id")
    private Long selectedInvoiceId;
}
