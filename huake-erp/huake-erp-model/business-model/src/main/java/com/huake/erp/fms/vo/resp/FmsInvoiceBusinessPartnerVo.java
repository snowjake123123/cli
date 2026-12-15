package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2023-12-02
 */
@Getter
@Setter
@ToString
@ApiModel("进项发票业务伙伴反参")
public class FmsInvoiceBusinessPartnerVo {

    private String name;

    private String type;
}
