package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serializable;
import java.util.List;

/**
 * 发票存根红冲VO
 *
 * @author jiangzc
 * @since 2026-08-26
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubRedRushVo", description = "发票存根红冲VO")
public class FmsInvoiceStubRedRushVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 发票存根主表信息
     */
    @ApiModelProperty("发票存根主表信息")
    @Valid
    private FmsInvoiceStubRedRushBaseVo stub;

    /**
     * 发票存根内容明细列表
     */
    @ApiModelProperty("发票存根内容明细列表")
    @Valid
    private List<FmsInvoiceStubDetail> stubDetailList;

    /**
     * 发票原件附件（选择已导入负数发票红冲时可不上传，由服务端校验）
     */
    @ApiModelProperty("发票原件附件")
    private List<BizFileReq> fileReq;

    /**
     * 其余附件
     */
    @ApiModelProperty("其余附件")
    private List<BizFileReq> otherFileReq;
}
