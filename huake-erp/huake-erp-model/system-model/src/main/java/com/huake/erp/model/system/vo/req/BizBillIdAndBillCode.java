package com.huake.erp.model.system.vo.req;


import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 单据id和单据编码
 *
 * @author xiaokang
 * @since 2025-06-19
 */
@Getter
@Setter
@ToString
public class BizBillIdAndBillCode {

    private Long billId;

    private String billCode;

}
