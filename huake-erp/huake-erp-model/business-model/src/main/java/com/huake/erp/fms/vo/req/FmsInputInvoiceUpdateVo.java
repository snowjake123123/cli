package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.util.List;

/**
 * 修改进项发票入参对象
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@ApiModel("修改进项发票入参对象")
public class FmsInputInvoiceUpdateVo {

    @ApiModelProperty("基础信息")
    @Valid
    private FmsInputInvoiceBaseUpdateVo baseUpdateVo;

    @ApiModelProperty("产品信息")
    @Valid
    private List<FmsOutputInvoiceProductUpdateVo> productUpdateVo;

    @ApiModelProperty("费用信息")
    @Valid
    private List<FmsOutputInvoiceCostUpdateVo> costUpdateVo;

    @ApiModelProperty("发票信息")
    @Valid
    private List<FmsOutputInvoiceInfo> invoiceInfos;
}
