package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.huake.erp.business.dao.SaleOrderDataMapper;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.system.util.AmountUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 描述：销售订单数据服务
 *
 * @author kimi
 * @since 2025-11-20
 **/
@Service
public class SaleOrderDataService {
    @Resource
    private SaleOrderDataMapper baseMapper;

    /**
     * 查询公司所有销售订单，以部门为维度统计订单总金额
     * 1、以部门为维度统计订单总金额
     * 2、查询部门tree
     * 3、父节点统计所有子节点金额包括本身
     * 4、返回
     */
    public Map<Long, BigDecimal> querySaleAmountGroupByDept(Long orgId, Integer year, List<Long> deptIds) {
        // 以部门为维度统计执行中、已完成订单总金额
        List<SaleQuotaInternalVo.DeptSaleAmount> saleData = new ArrayList<>();
        List<SaleQuotaInternalVo.DeptSaleAmount> saleNormData = baseMapper.querySaleAmountGroupByDept(orgId, year, deptIds);
        if (CollUtil.isNotEmpty(saleNormData)) {
            saleData.addAll(saleNormData);
        }
        // 以部门为维度统计已关闭销售订单的出库单销售金额
        List<SaleQuotaInternalVo.DeptSaleAmount> saleCloseData = baseMapper.querySaleCloseAmountGroupByDept(orgId, year, deptIds);
        if (CollUtil.isNotEmpty(saleCloseData)) {
            saleData.addAll(saleCloseData);
        }
        if (CollUtil.isEmpty(saleData)) {
            return MapUtil.newHashMap();
        }
        return saleData.stream().collect(Collectors.toMap(SaleQuotaInternalVo.DeptSaleAmount::getDeptId,
                SaleQuotaInternalVo.DeptSaleAmount::getSaleAmount,
                AmountUtil::addSevenPlaces));

    }

    /**
     * 查询公司所有销售订单，以部门为维度统计订单总金额
     * 1、以部门为维度统计订单总金额
     * 2、查询部门tree
     * 3、父节点统计所有子节点金额包括本身
     * 4、返回
     */
    public List<SaleQuotaInternalVo.DeptMonthSaleAmount> querySaleAmountGroupByDeptMonth(Long orgId, Integer year, List<Long> deptIds) {
        // 以部门为维度统计执行中、已完成订单总金额
        List<SaleQuotaInternalVo.DeptMonthSaleAmount> saleData = new ArrayList<>();
        List<SaleQuotaInternalVo.DeptMonthSaleAmount> saleNormData = baseMapper.querySaleAmountGroupByDeptMonth(orgId, year, deptIds);
        if (CollUtil.isNotEmpty(saleNormData)) {
            saleData.addAll(saleNormData);
        }
        // 以部门为维度统计已关闭销售订单的出库单销售金额
        List<SaleQuotaInternalVo.DeptMonthSaleAmount> saleCloseData = baseMapper.querySaleCloseAmountGroupByDeptMonth(orgId, year, deptIds);
        if (CollUtil.isNotEmpty(saleCloseData)) {
            saleData.addAll(saleCloseData);
        }
        return saleData;
    }

    /**
     * 查询公司所有销售订单，以部门为维度统计订单总金额
     * 1、以部门为维度统计订单总金额
     * 2、查询部门tree
     * 3、父节点统计所有子节点金额包括本身
     * 4、返回
     */
    public List<SaleQuotaInternalVo.UserMonthSaleAmount> querySaleAmountGroupByUserMonth(Long orgId, Integer year, List<Long> userIds,
                                                                                         List<Long> deptIds, Date startTime, Date endTime) {
        // 以部门为维度统计执行中、已完成订单总金额
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleData = new ArrayList<>();
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleNormData = baseMapper.querySaleAmountGroupByUserMonth(orgId, year, userIds, deptIds, startTime, endTime);
        if (CollUtil.isNotEmpty(saleNormData)) {
            saleData.addAll(saleNormData);
        }
        // 以部门为维度统计已关闭销售订单的出库单销售金额
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleCloseData = baseMapper.querySaleCloseAmountGroupByUserMonth(orgId, year, userIds, deptIds, startTime, endTime);
        if (CollUtil.isNotEmpty(saleCloseData)) {
            saleData.addAll(saleCloseData);
        }
        return saleData;
    }
}
