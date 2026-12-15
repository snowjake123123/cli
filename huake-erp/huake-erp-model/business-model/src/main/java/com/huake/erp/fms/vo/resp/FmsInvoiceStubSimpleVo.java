package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 发票存根简要信息VO（发票存根id + 发票号码）
 *
 * @author jiangzc
 * @since 2026-11-04
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubSimpleVo", description = "发票存根简要信息")
public class FmsInvoiceStubSimpleVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("发票号码")
    private String invoiceNum;
}
