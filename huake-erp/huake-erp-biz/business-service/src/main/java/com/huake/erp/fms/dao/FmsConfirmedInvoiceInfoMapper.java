package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsConfirmedInvoiceInfo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 已确认发票信息(FmsConfirmedInvoiceInfo)数据库访问层
 *
 * @author jiangzc
 * @since 2023-12-09
 */
@Mapper
public interface FmsConfirmedInvoiceInfoMapper extends BaseMapper<FmsConfirmedInvoiceInfo> {

    @InterceptorIgnore(tenantLine = "true")
    List<FmsConfirmedInvoiceInfo> getConfirmedInvoiceInfoNoTenant();
}
