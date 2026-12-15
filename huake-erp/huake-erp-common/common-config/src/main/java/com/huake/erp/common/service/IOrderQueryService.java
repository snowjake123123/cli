package com.huake.erp.common.service;

/**
 * 查询接口处理
 *
 * @author heyangyang
 * @since 2025-09-05
 */
public interface IOrderQueryService {

    /**
     * 判断单据是否存在
     * @param orderId 单据ID
     * @return 是否存在
     */
    boolean isOrderExists(Long orderId);

}
