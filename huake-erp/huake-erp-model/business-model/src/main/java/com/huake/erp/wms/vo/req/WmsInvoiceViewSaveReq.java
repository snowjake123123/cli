package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 出运计划单查看页面提交
 *
 * @author heyangyang
 * @since 2026-02-28
 */

@Getter
@Setter
public class WmsInvoiceViewSaveReq implements Serializable {

    @ApiModelProperty(value = "主键id")
    private Long invoiceId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instanceId;

}
