package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SrvServiceOrderItem;
import com.huake.erp.model.system.vo.req.SrvMyOrderReqVO;
import com.huake.erp.model.system.vo.resp.SrvMyOrderPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 服务订单明细行 Mapper（业务端只读：我的订单按明细行展示，
 * 行联单头取整单付款/时间/备注，模式与 TenantQuota 双端直查一致）。
 *
 * @author 杨海生
 * @since 2026-09-07
 */
@Mapper
public interface SrvServiceOrderItemMapper extends BaseMapper<SrvServiceOrderItem> {

    /**
     * 我的订单分页（明细行驱动，联单头过滤本租户已完成订单）。
     *
     * @param tenantId 登录租户ID（显式限定，拦截器同条件幂等）
     * @param reqVo    查询条件（服务类型/支付方式/时间范围+分页）
     * @param page     分页参数
     * @return 已购服务明细行列表页
     */
    Page<SrvMyOrderPageVo> getMyOrderPage(@Param("tenantId") Long tenantId,
                                          @Param("reqVo") SrvMyOrderReqVO reqVo,
                                          @Param("page") Page<SrvMyOrderPageVo> page);
}
