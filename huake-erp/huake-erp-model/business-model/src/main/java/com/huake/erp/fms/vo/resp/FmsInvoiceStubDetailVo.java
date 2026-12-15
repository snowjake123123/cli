package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 发票存根详情VO
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubDetailVo", description = "发票存根详情VO")
public class FmsInvoiceStubDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 发票存根主表信息
     */
    @ApiModelProperty("发票存根主表信息")
    private FmsInvoiceStub stub;

    /**
     * 发票存根内容明细列表
     */
    @ApiModelProperty("发票存根内容明细列表")
    private List<FmsInvoiceStubDetail> stubDetailList;

    /**
     * 发票存根核销明细列表
     */
    @ApiModelProperty("发票存根核销明细列表")
    private List<FmsInvoiceStubWriteOffDetail> writeOffDetailList;

    /**
     * 发票原件附件
     */
    @ApiModelProperty("发票原件附件")
    private List<BizFileResp> fileResp;
}
