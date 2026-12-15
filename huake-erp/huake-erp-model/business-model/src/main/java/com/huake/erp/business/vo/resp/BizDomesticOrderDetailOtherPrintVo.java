package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 内销订单其他信息
 *
 * @author heyangyang
 * @since 2024-06-13
 */
@Getter
@Setter
public class BizDomesticOrderDetailOtherPrintVo implements Serializable {

    /**
     * 收件地址
     */
    private String receivingAddress;

    /**
     * 结算方式名称
     */
    private String settlementMethodName;

}
