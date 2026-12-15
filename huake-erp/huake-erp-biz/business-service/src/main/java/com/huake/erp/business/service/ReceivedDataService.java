package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.business.vo.resp.SaleUserAmountRespVo;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.user.vo.req.SysUserDeptParamReqVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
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
public class ReceivedDataService {
    @Resource
    private FmsCollectionClaimRelateService claimRelateService;


    /**
     * 查询公司所有收款单，以部门为维度统计结汇总金额
     * 1、以部门为维度统计结汇总金额
     * 2、查询部门tree
     * 3、父节点统计所有子节点金额包括本身
     * 4、返回
     */
    public Map<Long, BigDecimal> queryReceivedAmountGroupByDept(Long orgId, Integer year) {
        // 以部门为维度统计订单总金额
        List<SaleQuotaInternalVo.DeptReceivedAmount> saleData = claimRelateService.queryReceivedAmountGroupByDept(orgId, year);
        if (CollUtil.isEmpty(saleData)) {
            return MapUtil.newHashMap();
        }
        return saleData.stream().collect(Collectors.toMap(SaleQuotaInternalVo.DeptReceivedAmount::getDeptId,
                SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount));
    }


    /**
     * 以人员为维度统计结汇总金额
     * 经与产品 @晓杰 沟通 收款认领单中的源制单人
     */
    public Map<String, BigDecimal> queryReceivedAmountGroupByDeptAndUser(Long orgId, Date year, List<Long> userIds, List<Long> deptIds) {
        // 以部门为维度统计订单总金额
        List<SaleUserAmountRespVo> saleData = claimRelateService.queryReceivedAmountGroupByDeptAndUser(orgId,
                DateUtil.beginOfYear(year), DateUtil.endOfYear(year), userIds, deptIds);
        if (CollUtil.isEmpty(saleData)) {
            return MapUtil.newHashMap();
        }
        return saleData.stream().collect(Collectors.toMap(s -> s.getUserId() + "_" + s.getDeptId(), SaleUserAmountRespVo::getAmount, (k1, k2) -> k1));
    }

    public List<SaleQuotaInternalVo.YearMonthReceivedAmount> queryReceivedAmountYears(Long orgId, List<Integer> years) {
        if (CollUtil.isEmpty(years)) {
            return CollUtil.newArrayList();
        }
        return claimRelateService.queryReceivedAmountYears(orgId, years);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryReceivedAmountDepts(List<Long> deptIds, Integer year) {
        return claimRelateService.queryReceivedAmountDepts(deptIds, year);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserDeptReceivedAmount(Integer year, List<SysUserDeptParamReqVo> userList) {
        return claimRelateService.queryUserDeptReceivedAmount(year, userList);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserMonthReceivedAmount(Integer year, List<Long> userIds, List<Long> deptIds, Long orgId, Date startTime, Date endTime) {
        return claimRelateService.queryUserMonthReceivedAmount(year, userIds, deptIds, orgId, startTime, endTime);
    }
}
