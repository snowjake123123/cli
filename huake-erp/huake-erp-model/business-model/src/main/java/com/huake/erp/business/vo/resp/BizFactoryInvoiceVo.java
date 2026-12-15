package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 直发数据获取
 *
 * @author heyangyang
 * @since 2025-02-08
 */
@Getter
@Setter
public class BizFactoryInvoiceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8720585397502025815L;

    /**
     * 产品id
     */
    private Long pdId;

    /**
     * 打包数量
     */
    private BigDecimal packingNum;

    /**
     * 包裹组id
     */
    private Long parcelGroupId;

    /**
     * 相同包裹数
     */
    private Integer parcelGroupCopyNum;

    /**
     * 工厂发货单id
     */
    private Long noticeId;

    /**
     * 销售订单id
     */
    private Long saleId;

    /**
     * 销售订单id-产品id
     *
     * @return saleId-pdId
     */
    public String getSaleIdPdId() {
        return saleId + "-" + pdId;
    }


}
