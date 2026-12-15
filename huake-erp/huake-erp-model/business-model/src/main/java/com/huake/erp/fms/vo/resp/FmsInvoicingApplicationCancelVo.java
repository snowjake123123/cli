package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 开票申请单作废
 *
 * @author heyangyang
 * @since 2024-11-13
 */
@Getter
@Setter
@ToString
public class FmsInvoicingApplicationCancelVo extends FmsInvoicingApplication implements Serializable {

    /**
     * 关联订单
     */
    List<FmsInvoicingOrder> orderList;

}
