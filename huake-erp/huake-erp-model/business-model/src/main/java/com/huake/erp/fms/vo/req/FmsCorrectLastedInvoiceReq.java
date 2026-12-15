package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-18
 */

@Getter
@Setter
@ToString
@ApiModel("刷新发票信息入参")
public class FmsCorrectLastedInvoiceReq {

    @ApiModelProperty(value = "发票类型 销项发票49/进项发票50")
    private Integer type;

    @ApiModelProperty(value = "发票信息")
    private List<FmsOutputInvoiceInfo> invoiceInfos;
}
