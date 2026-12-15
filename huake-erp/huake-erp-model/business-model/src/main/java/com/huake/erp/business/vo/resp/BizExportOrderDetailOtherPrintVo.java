package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 出口订单其他信息设置
 *
 * @author heyangyang
 * @since 2023-09-13
 */
@Getter
@Setter
@ToString
public class BizExportOrderDetailOtherPrintVo implements Serializable {

    /**
     * 交易信息 - 贸易术语名称
     */
    private String tradeTermName;

    /**
     * 收件人
     */
    private String addressee;

    /**
     * 收件人电话
     */
    private String receivingNumber;

    /**
     * 收件地址
     */
    private String receivingAddress;

    /**
     * 条款内容
     */
    private String clauseContent;

    /**
     * 运输方式名称
     */
    private String transportName;

    /**
     * 运输方式英文名称
     */
    private String transportEnName;

}
