package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销项发票 发票信息(FmsOutputInvoiceInfo)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Mapper
public interface FmsOutputInvoiceInfoMapper extends BaseMapper<FmsOutputInvoiceInfo> {

    void physicalDelInvoiceInfos(@Param("delIds") List<Long> delIds);

    /**
     * 统计指定存根下的有效引用发票数量
     * 有效：关联存根 + 存在正常状态（未反核销）的核销记录
     *
     * @param invoiceNums 发票存根编号
     * @return 有效引用数量
     */
    int countValidReferenceByInvoiceNums(@Param("invoiceNums") List<String> invoiceNums,
                                         @Param("orgId") Long orgId);

    /**
     * 查询所有销项发票信息（跨租户，不过滤tenant_id）
     *
     * @return 所有销项发票信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceInfo> getInvoiceInfoNoTenant();
}
