package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 发票存根保存VO
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FmsInvoiceStubSaveVo", description = "发票存根保存VO")
public class FmsInvoiceStubSaveVo {
    @ApiModelProperty("发票存根信息")
    private FmsInvoiceStub stub;

    @ApiModelProperty("发票原件附件")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("发票内容")
    private FmsInvoiceStubDetail stubDetail;
}
