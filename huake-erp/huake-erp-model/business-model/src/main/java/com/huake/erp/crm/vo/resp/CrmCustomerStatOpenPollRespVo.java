package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户公海数数据查询
 *
 * @author heyangyang
 * @since 2023-10-19
 */
@Getter
@Setter
public class CrmCustomerStatOpenPollRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7262551471807253605L;

    /**
     * 客户id
     */
    private Long customerId;

    /**
     * 分管人id集合
     */
    private Long userId;

}
