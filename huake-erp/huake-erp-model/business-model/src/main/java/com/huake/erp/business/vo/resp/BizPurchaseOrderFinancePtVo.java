package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import lombok.Getter;
import lombok.Setter;

/**
 * 打印模板需要的数据
 *
 * @author heyangyang
 * @since 2024-06-15
 */
@Getter
@Setter
public class BizPurchaseOrderFinancePtVo extends BizPurchaseOrderFinance {

    /**
     * 是否含税：是就是需要开票，展示开票，否就不用开票，展示不用开票
     */
    private String taxName;

}
