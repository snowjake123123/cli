package com.huake.erp.wms.vo.search;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Collection;

/**
 * 出运计划单产品信息查询
 *
 * @author heyangyang
 * @since 2025-05-23
 */

@Getter
@Setter
public class WmsInvoiceProductSelVo implements Serializable {

    @ApiModelProperty("出运计划单id集合")
    private Collection<Long> invoiceIdList;

    @ApiModelProperty("产品id集合")
    private Collection<Long> pdIdList;

    @ApiModelProperty("产品skuid集合")
    private Collection<Long> skuPdIdList;

    @ApiModelProperty("组织id")
    private Long orgId;
}
