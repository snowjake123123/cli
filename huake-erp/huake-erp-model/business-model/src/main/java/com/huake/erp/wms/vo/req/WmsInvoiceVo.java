package com.huake.erp.wms.vo.req;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 销售订单生成出运计划单的参数
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Accessors(chain = true)
@Builder
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsInvoiceVo implements Serializable {
    private static final long serialVersionUID = 289341585323448381L;

    /**
     * 基本信息
     */
    private WmsInvoiceBaseVo base;
    /**
     * 产品信息
     */
    private List<WmsInvoiceProductVo> pdList;
}


