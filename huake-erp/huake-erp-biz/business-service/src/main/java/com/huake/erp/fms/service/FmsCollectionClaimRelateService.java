package com.huake.erp.fms.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.business.vo.resp.SaleUserAmountRespVo;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsCollectionClaimRelateMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.vo.req.FmsCollectionClaimRelatePageVo;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.req.SysUserDeptParamReqVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 收款认领单关联订单业务
 *
 * @author kimi
 * @since 2023-05-25
 */
@Service
@Slf4j
public class FmsCollectionClaimRelateService extends ServiceImpl<FmsCollectionClaimRelateMapper,
        FmsCollectionClaimRelate> {

    @Resource
    private FmsCollectionClaimService fmsCollectionClaimService;
    @Resource
    private SysUserQueryService userQueryService;

    /**
     * 根据收款认领单ID集统计结汇手续费人民币总金额
     *
     * @param orderIds
     * @return
     */
    public BigDecimal totalForeignExchangeSettlementFeeAmountRmb(List<Long> orderIds) {
        BigDecimal totalArrivalFeeAmount = BigDecimal.ZERO;
        if (CollectionUtils.isEmpty(orderIds)) {
            return totalArrivalFeeAmount;
        }
        // 查询出已完成的外汇到账单
        List<FmsCollectionClaim> doneCollectionClaims = fmsCollectionClaimService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsCollectionClaim>()
                        .in(FmsCollectionClaim::getSourceBillId, orderIds)
                        .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                        .eq(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(doneCollectionClaims)) {
            // 查询出已完成的外汇到账单对应的未作废的关联单据
            List<Long> foreignOrderIds = doneCollectionClaims.stream().map(FmsCollectionClaim::getOrderId).toList();
            List<FmsCollectionClaimRelate> foreignRelates = list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                    .in(FmsCollectionClaimRelate::getOrderId, foreignOrderIds)
                    .eq(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
            // 外汇到账单的结汇手续费总和
            BigDecimal foreignTotalArrivalFeeAmount = foreignRelates.stream()
                    .filter(fms -> ObjectUtil.isNotNull(fms.getForeignExchangeSettlementFee()) && ObjectUtil.isNotNull(fms.getExchangeSettlementRate()))
                    .map(fms -> AmountUtil.multiplySevenPlaces(fms.getExchangeSettlementRate(), fms.getForeignExchangeSettlementFee()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalArrivalFeeAmount = AmountUtil.addSevenPlaces(totalArrivalFeeAmount, foreignTotalArrivalFeeAmount);
            // 过滤掉出已生成生成外汇到账单，且外汇到账单已完成的的收款认领单id
            List<Long> hasForeignOrderIds = doneCollectionClaims.stream().map(FmsCollectionClaim::getSourceBillId).toList();
            CollUtil.disjunction(orderIds, hasForeignOrderIds);
        }

        // 查询出未完成的外汇到账单，排除掉外汇到账单未完成的收款认领单id
        List<FmsCollectionClaim> todoCollectionClaims = fmsCollectionClaimService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsCollectionClaim>()
                        .in(FmsCollectionClaim::getSourceBillId, orderIds)
                        .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                        .ne(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(todoCollectionClaims)) {
            CollUtil.disjunction(orderIds, todoCollectionClaims.stream().map(FmsCollectionClaim::getSourceBillId).toList());
        }
        //collectionClaimOrderIds 剩余的都是未生成外汇到账单的收款认领单id
        //查询对应的收款认领单结汇手续费
        List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                .in(FmsCollectionClaimRelate::getOrderId, orderIds)
                .eq(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(fmsCollectionClaimRelates)) {
            // 结汇手续费总和
            BigDecimal claimTotalArrivalFeeAmount = fmsCollectionClaimRelates.stream()
                    .filter(fms -> ObjectUtil.isNotNull(fms.getForeignExchangeSettlementFee()) && ObjectUtil.isNotNull(fms.getExchangeSettlementRate()))
                    .map(fms -> AmountUtil.multiplySevenPlaces(fms.getExchangeSettlementRate(), fms.getForeignExchangeSettlementFee()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalArrivalFeeAmount = AmountUtil.addSevenPlaces(totalArrivalFeeAmount, claimTotalArrivalFeeAmount);
        }
        return totalArrivalFeeAmount;
    }

    /**
     * 根据订单ID集统计收汇手续费人民币总金额
     *
     * @param orderIds
     * @return
     */
    public BigDecimal totalForeignExchangeCollectionFeeAmountRmb(List<Long> orderIds) {
        if (CollectionUtils.isEmpty(orderIds)) {
            return BigDecimal.ZERO;
        }

        return baseMapper.totalForeignExchangeCollectionFeeAmountRmb(orderIds);
    }

    /**
     * 查询权限范围关联订单信息
     *
     * @param orderIds 收款认领单单据主键集合
     * @return 查询结果
     */
    public List<FmsCollectionClaimRelate> getAuthRelateList(List<Long> orderIds, boolean needCal) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PermissionParamVo paramVo = new PermissionParamVo();
        paramVo.setUserId(user.getUserId());
        List<FmsCollectionClaimRelate> relates = baseMapper.selectByOrderIds(orderIds, paramVo);
        if (CollUtil.isEmpty(relates)) {
            return Lists.newArrayList();
        }
        //  获取累计实收金额查询
        Map<Long, FmsCollectionClaimRelate> historicalRelateMap = getHistoricalRelateMap(relates.stream()
                .map(FmsCollectionClaimRelate::getRelatedOrderId).collect(Collectors.toSet()));
        Map<Long, SysUserListVo> userMap = getClaimantMap(relates);
        if (needCal) {
            relates.forEach(r -> {
                FmsCollectionClaimRelate relateHistorical = historicalRelateMap.get(r.getRelatedOrderId());
                if (Objects.nonNull(relateHistorical)) {
                    r.setReceivedAmount(relateHistorical.getRemittanceAmount().add(relateHistorical.getForeignExchangeCollectionFee()));
                } else {
                    r.setReceivedAmount(BigDecimal.ZERO);
                }
                BigDecimal unreceivedAmount = r.getOrderAmount().subtract(r.getReceivedAmount())
                        .subtract(Objects.isNull(r.getRemittanceAmount())
                                ? BigDecimal.ZERO : r.getRemittanceAmount())
                        .subtract(Objects.isNull(r.getForeignExchangeCollectionFee())
                                ? BigDecimal.ZERO : r.getForeignExchangeCollectionFee());
                r.setUnreceivedAmount(unreceivedAmount.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : unreceivedAmount);
            });
        }
        setClaimList(relates, userMap, user);
        return relates;
    }

    private void setClaimList(List<FmsCollectionClaimRelate> relates, Map<Long, SysUserListVo> userMap, SecurityUserInfo user) {
        relates.forEach(s -> {
            s.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(s.getSourceOrderType()));
            if (!Objects.equals(s.getSourceCreateBy(), CommonConstants.SYSTEM_BY) && userMap.containsKey(s.getSourceCreateBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceCreateBy()));
            }
            if (s.getClaimantList().stream().noneMatch(u -> u.getUserId().equals(s.getSourceOrderCooperationBy()))
                    && !Objects.equals(s.getSourceOrderCooperationBy(), CommonConstants.ZERO_LONG)
                    && Objects.nonNull(s.getSourceOrderCooperationBy())
                    && userMap.containsKey(s.getSourceOrderCooperationBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceOrderCooperationBy()));
            }
            if (s.getClaimantList().stream().noneMatch(u -> u.getUserId().equals(s.getSourceOrderCreateBy()))
                    && !Objects.equals(s.getSourceOrderCreateBy(), CommonConstants.SYSTEM_BY)
                    && Objects.nonNull(s.getSourceOrderCreateBy())
                    && userMap.containsKey(s.getSourceOrderCreateBy())) {
                s.getClaimantList().add(userMap.get(s.getSourceOrderCreateBy()));
            }
            if (s.getClaimantList().stream().noneMatch(u -> u.getUserId().equals(s.getClaimantId()))
                    && Objects.nonNull(s.getClaimantId())
                    && userMap.containsKey(s.getClaimantId())) {
                s.getClaimantList().add(userMap.get(s.getClaimantId()));
            }
            if (s.getClaimantList().stream().noneMatch(u -> u.getUserId().equals(user.getUserId()))) {
                s.getClaimantList().add(BeanUtil.copyProperties(user, SysUserListVo.class));
            }
            if (s.getClaimantList().stream().noneMatch(u -> u.getUserId().equals(user.getOriginalUser().getUserId()))) {
                s.getClaimantList().add(BeanUtil.copyProperties(user.getOriginalUser(), SysUserListVo.class));
            }
        });
    }

    /**
     * 查询全部关联订单信息
     *
     * @param orderIds 收款认领单单据主键集合
     * @return 查询结果
     */
    public List<FmsCollectionClaimRelate> getAllRelateList(List<Long> orderIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<FmsCollectionClaimRelate> relateList = baseMapper.selectAllByOrderIds(orderIds);
        if (CollUtil.isNotEmpty(relateList)) {
            Map<Long, SysUserListVo> userMap = getClaimantMap(relateList);
            setClaimList(relateList, userMap, user);
        }

        return relateList;
    }

    private Map<Long, SysUserListVo> getClaimantMap(List<FmsCollectionClaimRelate> records) {
        Set<Long> userIds = new HashSet<>();
        Set<Long> preparedIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceOrderCreateBy())
                        && !Objects.equals(r.getSourceOrderCreateBy(), CommonConstants.SYSTEM_BY))
                .map(FmsCollectionClaimRelate::getSourceOrderCreateBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(preparedIds)) {
            userIds.addAll(preparedIds);
        }
        Set<Long> creatorIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceCreateBy())
                        && !Objects.equals(r.getSourceCreateBy(), CommonConstants.SYSTEM_BY))
                .map(FmsCollectionClaimRelate::getSourceCreateBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(creatorIds)) {
            userIds.addAll(creatorIds);
        }
        Set<Long> coopIds = records.stream()
                .filter(r -> Objects.nonNull(r.getSourceOrderCooperationBy())
                        && !Objects.equals(r.getSourceOrderCooperationBy(), CommonConstants.ZERO_LONG))
                .map(FmsCollectionClaimRelate::getSourceOrderCooperationBy).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(coopIds)) {
            userIds.addAll(coopIds);
        }
        Set<Long> claimantIds = records.stream()
                .map(FmsCollectionClaimRelate::getClaimantId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(claimantIds)) {
            userIds.addAll(claimantIds);
        }
        Set<SysUserListVo> userSet = userQueryService.getUserListVoByIds(userIds);
        return userSet.stream().collect(Collectors.toMap(SysUserListVo::getUserId, u -> u));
    }

    /**
     * 查询源单历史收款认领数据
     *
     * @param sourceOrderIds 源单ids
     * @return 查询结果
     */
    public Map<Long, FmsCollectionClaimRelate> getHistoricalRelateMap(Set<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return MapUtil.newHashMap();
        }
        List<FmsCollectionClaimRelate> historicalClaimRecord = baseMapper.getHistoricalClaimRecord(sourceOrderIds);
        if (CollUtil.isEmpty(historicalClaimRecord)) {
            return MapUtil.newHashMap();
        }
        List<FmsCollectionClaimRelate> relates = BeanUtil.copyToList(historicalClaimRecord, FmsCollectionClaimRelate.class);
        return relates.stream()
                .collect(Collectors.toMap(FmsCollectionClaimRelate::getRelatedOrderId,
                        Function.identity(), (r1, r2) -> {
                            r2.setRemittanceAmount(r1.getRemittanceAmount().add(r2.getRemittanceAmount()));
                            r2.setForeignExchangeCollectionFee(r1.getForeignExchangeCollectionFee()
                                    .add(r2.getForeignExchangeCollectionFee()));
                            return r2;
                        }));
    }

    /**
     * 根据单据id集合删除
     *
     * @param idList 单据id集合
     */
    public void deleteByOrderIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        baseMapper.deleteByOrderIds(idList);
    }

    /**
     * 批量插入
     *
     * @param relatedList 关联订单实体集合
     * @param orderId     收款认领单主键id
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertAll(List<FmsCollectionClaimRelate> relatedList, Long orderId) {
        //未收金额=订单金额 - 收汇金额 - 收款手续费- 【同一源单编号对应的历史“收款认领单”的（收汇金额及收汇手续费）】
        Long tenantId = SecurityUtil.getUser().getTenantId();
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();

        for (FmsCollectionClaimRelate r : relatedList) {
            r.setOrderId(orderId);
            r.setTenantId(tenantId);
            r.setStandardCurrencyName(baseCurrency);
            r.setId(IdWorker.getId());
        }
        baseMapper.insertBatch(relatedList);
    }

    /**
     * 收款认领单关联单据分页查询
     *
     * @param reqVo 查询条件
     * @return 查询结果
     */
    public Page<FmsCollectionClaimRelate> pageRelate(FmsCollectionClaimRelatePageVo reqVo) {
        // 无收款认领单不查询数据
        if (Objects.isNull(reqVo.getOrderId())) {
            return PageUtil.getPage(Lists.newArrayList(), reqVo.getPageNum(), reqVo.getPageSize());
        }
        // 判断是否具有财务提交按钮权限 有的话认为是财务 没有则认为是销售
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.getMenuList().stream()
                .noneMatch(m -> Objects.equals(m.getPermission(), PermissionPrefixConstants.FMS_CLAIM_SUBMIT_PERMISSION))) {
            reqVo.setSourceOrderCreateBy(user.getUserId());
        }

        Page<FmsCollectionClaimRelate> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.pageRelate(page, reqVo);
    }

    /**
     * 批量新增和修改关联订单
     */
    @Transactional(rollbackFor = Exception.class)
    public void addOrUpdateBatch(List<FmsCollectionClaimRelate> addOrUpdateRelateList) {
        saveOrUpdateBatch(addOrUpdateRelateList);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryReceivedAmountGroupByDept(Long orgId, Integer year) {
        return baseMapper.queryReceivedAmountGroupByDept(orgId, year);
    }

    public List<SaleUserAmountRespVo> queryReceivedAmountGroupByDeptAndUser(Long orgId, DateTime beginOfYear,
                                                                            DateTime endOfYear, List<Long> userIds,
                                                                            List<Long> deptIds) {
        return baseMapper.queryReceivedAmountGroupByDeptAndUser(orgId, beginOfYear, endOfYear, userIds, deptIds);
    }

    public List<SaleQuotaInternalVo.YearMonthReceivedAmount> queryReceivedAmountYears(Long orgId,
                                                                                      List<Integer> years) {
        return baseMapper.queryReceivedAmountYears(orgId, years);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryReceivedAmountDepts(List<Long> deptIds, Integer year) {
        return baseMapper.queryReceivedAmountDepts(deptIds, year);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserDeptReceivedAmount(Integer year, List<SysUserDeptParamReqVo> userList) {
        return baseMapper.queryUserDeptReceivedAmount(year, userList);
    }

    public List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserMonthReceivedAmount(Integer year, List<Long> userIds, List<Long> deptIds, Long orgId, Date startTime, Date endTime) {
        return baseMapper.queryUserMonthReceivedAmount(year, userIds, deptIds, orgId, startTime, endTime);
    }
}
