package com.huake.erp.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.vo.req.SrvMyOrderReqVO;
import com.huake.erp.model.system.vo.resp.SrvMyOrderPageVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SrvServiceOrderItemMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 业务端"我的订单-已购服务"只读查询（按明细行展示：一行=一个商品，同单号可多行）。
 * 数据范围：仅本租户 + 已完成订单（未完成订单对客户不可见）；
 * 租户隔离由 erp 端租户拦截器自动追加 tenant_id 条件
 * （sys_service_order 不在 MybatisTenantHandler 白名单），业务代码仍显式限定状态与租户。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Slf4j
@Service
public class SrvMyOrderService {

    @Resource
    private SrvServiceOrderItemMapper srvServiceOrderItemMapper;

    /**
     * 分页查询本租户已购服务（仅已完成订单，明细行粒度，按订单时间倒序、行ID升序）。
     *
     * @param reqVo 查询条件（服务类型按明细行过滤/支付方式/时间范围+分页）
     * @return 已购服务明细行列表页
     */
    public Page<SrvMyOrderPageVo> getPage(SrvMyOrderReqVO reqVo) {
        Page<SrvMyOrderPageVo> result = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 1. 未登录上下文保护（仿 TenantEmailMarketingQuotaLogService.getLogs 判空模式）
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || simpleUser.getTenantId() == null) {
            return result;
        }
        // 2. 只读查询本租户已完成订单的明细行（显式租户+状态条件，语义自文档化；拦截器同条件幂等）
        return srvServiceOrderItemMapper.getMyOrderPage(simpleUser.getTenantId(), reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
    }
}
