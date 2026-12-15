package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SrvServiceOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 服务订单 Mapper（业务端只读，直查管理端维护的 sys_service_order 同库表，
 * 模式与 TenantQuota 双端直查一致）。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Mapper
public interface SrvServiceOrderMapper extends BaseMapper<SrvServiceOrder> {
}
