package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 打印链路使用的单据编号与收款账户信息，承载文件名拼接所需的单据业务名称
 *
 * @author 杨海生
 * @since 2024-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("订单编号和收款账户Vo")
public class BizExcelPrintCodeAccountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5907209993867649094L;

    /**
     * 订单编号
     */
    private String orderCode;

    /**
     * 订单 ID
     */
    private Long orderId;

    /**
     * 选择银行账户
     */
    private Long collectionAccountId;

    /**
     * 单据业务名称，自定义表单场景承载表单类型名（如“请假单”），用于打印文件名拼接
     */
    private String orderName;
}
