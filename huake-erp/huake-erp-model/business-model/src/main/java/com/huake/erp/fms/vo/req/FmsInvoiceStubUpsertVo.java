package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

/**
 * 发票存根新增/修改VO
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubUpsertVo", description = "发票存根新增/修改VO")
public class FmsInvoiceStubUpsertVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 发票存根主表信息
     */
    @ApiModelProperty("发票存根主表信息")
    @Valid
    private FmsInvoiceStub stub;

    /**
     * 发票存根内容明细列表
     */
    @ApiModelProperty("发票存根内容明细列表")
    @Valid
    private List<FmsInvoiceStubDetail> stubDetailList;

    /**
     * 发票原件附件
     */
    @ApiModelProperty("发票原件附件")
    @NotEmpty(message = "发票原件不能为空")
    private List<BizFileReq> fileReq;
}
