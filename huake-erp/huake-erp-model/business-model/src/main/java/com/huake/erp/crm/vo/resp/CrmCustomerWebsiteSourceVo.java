package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户网站清洗源数据
 *
 * @author lwk
 * @since 2026-05-14
 */
@Getter
@Setter
public class CrmCustomerWebsiteSourceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long customerId;

    private Long orgId;

    private Long tenantId;

    private String website;
}
