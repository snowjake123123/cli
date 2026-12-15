package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;

import java.io.Serial;

/**
 * 私海团队客户与可见公海客户合并分页查询条件。
 *
 * @author heyangyang
 * @since 2026-09-28
 */
@ApiModel(value = "CrmPrivateOpenCustomerPageReqVo", description = "私海团队客户与可见公海客户合并分页查询条件")
public class CrmPrivateOpenCustomerPageReqVo extends CrmCustomerBaseDynamicDataPageSelVo {

    @Serial
    private static final long serialVersionUID = 1L;
}
