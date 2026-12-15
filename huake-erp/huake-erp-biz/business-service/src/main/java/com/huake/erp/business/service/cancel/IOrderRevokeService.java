package com.huake.erp.business.service.cancel;

import com.huake.erp.business.util.RevokeHandlerContext;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;

/**
 * 订单撤回处理器接口
 * <p>
 * 所有支持撤回操作的单据类型服务需要实现此接口，
 * 并通过 {@link com.huake.erp.common.annotation.RevokeHandler} 注解标记支持的单据类型。
 * <p>
 * 由 {@link RevokeHandlerContext} 统一管理和路由。
 *
 * @author heyangyang
 * @since 2025-06-25
 */
public interface IOrderRevokeService {

    /**
     * 校验订单是否可以撤回
     *
     * @param sourceOrderId   源单ID
     * @param sourceOrderType 源单类型
     * @return 校验结果
     */
    BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType);

    /**
     * 执行订单撤回
     *
     * @param sourceOrderId   源单ID
     * @param sourceOrderType 源单类型
     * @return 撤回结果
     */
    default BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
    }

}
