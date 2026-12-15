package com.huake.erp.follower.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.follower.dao.FollowerAllocationMapper;
import com.huake.erp.follower.entity.FollowerConfig;
import com.huake.erp.follower.entity.FollowerConfigUser;
import com.huake.erp.follower.entity.FollowerDirectRule;
import com.huake.erp.follower.enums.FollowerAllocationRuleTypeEnum;
import com.huake.erp.follower.enums.FollowerDirectRuleTargetTypeEnum;
import com.huake.erp.follower.vo.resp.SaleOrderCommonInfoRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import static com.huake.erp.follower.service.FollowerConfigService.DOMESTIC_FOLLOWER_TYPE;

/**
 * 跟单分配服务
 * 处理各种分配规则的逻辑
 * <p>
 * 分配优先级：
 * 1. 复购分配（如果开启）- 查客户主体最后一次订单的跟单员
 * 2. 轮流/空闲/定向分配（三选一）
 * 3. 都无法匹配时指派给指定管理人员
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerAllocationService {

    @Resource
    private FollowerConfigService followerConfigService;

    @Resource
    private FollowerConfigUserService followerConfigUserService;

    @Resource
    private FollowerDirectRuleService followerDirectRuleService;

    @Resource
    private FollowerUserService followerUserService;

    @Resource
    private FollowerAllocationMapper followerAllocationMapper;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BpChargeUserService bpChargeUserService;

    // ==================== 1. 原有跟单分配方法（保持不变） ====================

    /**
     * 分配跟单员（兼容旧调用，默认内销配置）
     *
     * @param orderType  订单类型(sale/purchase) - 旧参数，仅做标记用
     * @param customerId 客户ID（复购分配需要）
     * @param makerId    制单人ID
     * @param deptId     部门ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     * @return 分配的跟单员ID
     */
    public Long allocateFollower(String orderType,
                                 Long customerId,
                                 Long makerId,
                                 Long deptId,
                                 Long orgId,
                                 Long tenantId) {
        return allocateFollower(DOMESTIC_FOLLOWER_TYPE, customerId, makerId, deptId, orgId, tenantId);
    }

    /**
     * 分配跟单员
     * <p>
     * 降级策略（5.1）：
     * 1. 客户返单（复购分配）→ 上次跟单员
     * 2. 分配规则（轮流/空闲/定向）
     * 3. 指定预设（管理人员）
     * 4. 留空
     *
     * @param configOrderType 配置订单类型：1-内销，2-出口
     * @param customerId      客户ID（复购分配需要）
     * @param makerId         制单人ID
     * @param deptId          部门ID
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @return 分配的跟单员ID
     */
    public Long allocateFollower(Integer configOrderType,
                                 Long customerId,
                                 Long makerId,
                                 Long deptId,
                                 Long orgId,
                                 Long tenantId) {
        // 1. 获取配置（按订单类型区分）
        FollowerConfig config;
        if (configOrderType != null) {
            config = followerConfigService.getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, configOrderType);
        } else {
            config = followerConfigService.getBaseMapper().selectByOrgId(orgId, tenantId);
        }
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.info("跟单配置未开启，跳过分配 orgId={}", orgId);
            return null;
        }

        // 2. 尝试复购分配（优先级最高）
        if (Objects.equals(config.getRepurchaseRule(), 1)) {
            Long repurchaseUserId = allocateByRepurchaseWithConfig(config, customerId, orgId, tenantId);
            if (repurchaseUserId != null && !followerUserService.isUserDisabled(repurchaseUserId, orgId)) {
                log.info("复购分配结果: userId={}, customerId={}", repurchaseUserId, customerId);
                return repurchaseUserId;
            }
            log.info("复购分配未命中或跟单员已禁用，进入后续规则 customerId={}", customerId);
        }

        // 3. 获取可用跟单人员列表
        List<FollowerConfigUser> followerUsers = followerConfigUserService.getUsersByConfigId(config.getId());
        if (CollUtil.isEmpty(followerUsers)) {
            log.warn("跟单人员清单为空 orgId={}", orgId);
            return getManagerUserIdIfEnabled(config);
        }
        List<Long> followerUserIds = followerUsers.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList());

        // 过滤禁用用户，保持配置中的添加顺序
        List<Long> availableUserIds = followerUserService.filterUserEnabled(followerUserIds);
        if (CollUtil.isEmpty(availableUserIds)) {
            log.warn("无可用跟单人员，指派给管理人员 orgId={}", orgId);
            return getManagerUserIdIfEnabled(config);
        }

        // 4. 根据分配规则类型执行分配
        Integer ruleType = config.getAllocationRuleType();
        Long allocatedUserId = executeAllocationByRuleType(config, availableUserIds, ruleType,
                // 定向分配匹配逻辑：跟单场景匹配制单人/部门
                (rule, targetIds) -> matchDirectRuleForFollower(rule, targetIds, makerId, deptId),
                // 空闲分配统计逻辑：跟单场景统计跟单员订单数
                (userIds, cfg) -> followerAllocationMapper.selectFollowerOrderCount(
                        userIds, orgId, tenantId, 30, cfg.getOrderType()),
                orgId);

        // 5. 如果分配失败，指派给管理人员（需选项已开启）
        if (allocatedUserId == null) {
            log.info("分配规则未匹配到跟单员，尝试指派给管理人员 orgId={}", orgId);
            allocatedUserId = getManagerUserIdIfEnabled(config);
        }

        return allocatedUserId;
    }

    // ==================== 2. 新增：供货制单分配 ====================

    /**
     * 分配供货计划单制单人
     * <p>
     * 降级策略（PRD 5.1）：
     * 1. 询价支持规则 → 采购报价人（单人）
     * 2. 轮流/空闲/定向分配
     * 3. 指定预设管理人员
     * 4. 留空
     *
     * @param saleId   销售单ID（询价支持规则需要）
     * @param saleType 销售单类型（询价支持规则需要）
     * @param pdIds    产品IDs（询价分配需要）
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 分配的制单人ID
     */
    public Long allocateSupplyOrderMaker(Long saleId, Integer saleType, List<Long> pdIds, Long orgId, Long tenantId) {
        if (saleId == null) {
            return null;
        }
        // 1. 获取供货制单配置（orderType=3）
        FollowerConfig config = followerConfigService.getBaseMapper()
                .selectByOrgIdAndOrderType(orgId, tenantId, 3);
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.info("供货制单配置未开启，跳过分配 orgId={}", orgId);
            return null;
        }
        Long managerUserIdIfEnabled = getManagerUserIdIfEnabled(config);
        SaleOrderCommonInfoRespVo saleOrderCommonInfo = followerAllocationMapper.selectSaleOrderCommonInfo(saleId);
        // 2. 尝试询价支持分配（优先级最高）
        if (Objects.equals(config.getInquirySupportRule(), 1)) {
            Long inquiryUserId = allocateByInquirySupport(saleId, saleType, pdIds, orgId);
            if (Objects.equals(inquiryUserId, CommonConstants.SYSTEM_BY)) {
                return managerUserIdIfEnabled;
            }
            if (inquiryUserId != null && !followerUserService.isUserDisabled(inquiryUserId, orgId)) {
                log.info("询价支持分配结果: userId={}, saleId={}", inquiryUserId, saleId);
                return inquiryUserId;
            }
            log.info("询价支持分配未命中或人员已禁用，进入后续规则 saleId={}", saleId);
        }

        // 3. 获取可用供货计划员列表
        List<FollowerConfigUser> supplyUsers = followerConfigUserService.getUsersByConfigId(config.getId());
        if (CollUtil.isEmpty(supplyUsers)) {
            log.warn("供货计划员清单为空 orgId={}", orgId);
            return managerUserIdIfEnabled;
        }

        List<Long> followerUserIds = supplyUsers.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList());

        // 过滤禁用用户，保持配置中的添加顺序
        List<Long> availableUserIds = followerUserService.filterUserEnabled(followerUserIds);
        if (CollUtil.isEmpty(availableUserIds)) {
            log.warn("无可用供货计划员，指派给管理人员 orgId={}", orgId);
            return managerUserIdIfEnabled;
        }

        // 4. 执行分配规则（轮流/空闲/定向）
        Integer ruleType = config.getAllocationRuleType();
        Long allocatedUserId = executeAllocationByRuleType(config, availableUserIds, ruleType,
                // 定向分配匹配逻辑： 根据业务对象匹配
                (rule, targetIds) -> matchDirectRuleForFollower(rule, targetIds,
                        saleOrderCommonInfo.getPreparedBy(), saleOrderCommonInfo.getDeptId()),
                // 空闲分配统计逻辑： 统计供货计划员负责的未完成供货计划单数量
                (userIds, cfg) -> followerAllocationMapper.selectSupplyOrderCount(
                        userIds, orgId, 30),
                orgId);

        // 5. 降级到管理人员
        if (allocatedUserId == null) {
            log.info("供货分配规则未匹配，尝试指派给管理人员 orgId={}", orgId);
            allocatedUserId = managerUserIdIfEnabled;
        }

        return allocatedUserId;
    }

    // ==================== 3. 新增：采购制单分配 ====================

    /**
     * 分配采购订单制单人
     * <p>
     * 降级策略（PRD 5.1）：
     * 1. 源单分配规则 → 上游供货计划单制单人
     * 2. 分管分配规则 → 供货商分管人（单人）
     * 3. 轮流/空闲/定向分配
     * 4. 指定预设管理人员
     * 5. 留空
     *
     * @param saleId      上游供货计划单ID（源单分配需要）
     * @param supplierIds 供货商IDs（分管分配需要）
     * @param orgId       组织ID
     * @param tenantId    租户ID
     * @return 分配的制单人ID
     */
    public Map<Long, Long> allocatePurchaseOrderMaker(Long saleId, Long preparedId, List<Long> supplierIds,
                                                      Long orgId, Long tenantId) {
        Map<Long, Long> result = new HashMap<>();
        if (saleId == null || CollUtil.isEmpty(supplierIds)) {
            return result;
        }
        SaleOrderCommonInfoRespVo saleOrderCommonInfo = followerAllocationMapper.selectSaleOrderCommonInfo(saleId);
        // 1. 获取采购制单配置（orderType=4）
        FollowerConfig config = followerConfigService.getBaseMapper()
                .selectByOrgIdAndOrderType(orgId, tenantId, 4);
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.info("采购制单配置未开启，跳过分配 orgId={}", orgId);
            return result;
        }

        // 2. 尝试源单分配（优先级最高）
        if (Objects.equals(config.getSourceOrderAllocationRule(), 1)) {
            if (preparedId != null && !followerUserService.isUserDisabled(preparedId, orgId)) {
                log.info("源单分配结果: userId={}, saleId={}", preparedId, saleId);
                supplierIds.forEach(supplierId -> result.put(supplierId, preparedId));
                return result;
            }
            log.info("源单分配未命中或制单人已禁用，进入后续规则 saleId={}", saleId);
        }
        Long managerUserIdIfEnabled = getManagerUserIdIfEnabled(config);
        // 3. 尝试分管分配
        if (Objects.equals(config.getDistributionRule(), 1)) {
            allocateBySupplierCharge(supplierIds, result);
            if (CollUtil.isNotEmpty(result)) {
                log.info("分管分配结果: result={}, supplierIds={}", result, supplierIds);
                // 过滤已分配的，剩余继续走后续规则
                supplierIds = supplierIds.stream()
                        .filter(id -> !result.containsKey(id))
                        .collect(Collectors.toList());
            }
            for (Map.Entry<Long, Long> entry : result.entrySet()) {
                if (Objects.equals(entry.getValue(), CommonConstants.SYSTEM_BY)) {
                    entry.setValue(managerUserIdIfEnabled);
                }
            }
            if (CollUtil.isEmpty(supplierIds)) {
                return result;
            }
        }

        // 4. 获取可用采购人员列表
        List<FollowerConfigUser> purchaseUsers = followerConfigUserService.getUsersByConfigId(config.getId());
        if (CollUtil.isEmpty(purchaseUsers)) {
            log.warn("采购人员清单为空 orgId={}", orgId);
            supplierIds.forEach(supplierId -> result.put(supplierId, managerUserIdIfEnabled));
            return result;
        }

        List<Long> followerUserIds = purchaseUsers.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList());

        // 过滤禁用用户，保持配置中的添加顺序
        List<Long> availableUserIds = followerUserService.filterUserEnabled(followerUserIds);
        if (CollUtil.isEmpty(availableUserIds)) {
            log.warn("无可用采购人员，指派给管理人员 orgId={}", orgId);
            supplierIds.forEach(supplierId -> result.put(supplierId, managerUserIdIfEnabled));
            return result;
        }

        // 5. 执行分配规则（轮流/空闲/定向）- 先批量查询数据，再内存计算
        batchAllocationByRule(supplierIds, orgId, config, saleOrderCommonInfo, availableUserIds, result, managerUserIdIfEnabled);
        // 6. 如果分配失败，指派给管理人员（需选项已开启）
        for (Map.Entry<Long, Long> entry : result.entrySet()) {
            // 6. 如果分配失败，指派给管理人员（需选项已开启）
            if (Objects.isNull(entry.getValue())) {
                entry.setValue(managerUserIdIfEnabled);
            }
        }
        return result;
    }
    // ==================== 新增：物流制单分配（销售分配规则） ====================

    /**
     * 分配物流制单人（出运计划单/报关单证）
     * <p>
     * 销售分配规则：使用销售订单最后一次出运计划/报关单证的制单人
     * <p>
     * 流程一（出运计划单，billType=18）：
     * 1. 查询销售订单最近一次出运计划单的制单人 → 存在且可用则分配
     * 2. 查询销售订单最近一次报关单证的制单人 → 存在且可用则分配
     * 3. 执行预设的制单人分配规则（轮流/空闲/定向）
     * 4. 指定预设管理人员
     * <p>
     * 流程二（报关单证，billType=27）：
     * 1. 查询销售订单最近一次报关单证的制单人 → 存在且可用则分配
     * 2. 查询销售订单最近一次出运计划单的制单人 → 存在且可用则分配
     * 3. 执行预设的制单人分配规则（轮流/空闲/定向）
     * 4. 指定预设管理人员
     *
     * @param billType 单据类型（BizSourceBillTypeEnum：18=出运计划单，27=报关单证）
     * @param saleId   销售订单ID
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 分配的制单人ID
     */
    public Long allocateSalesOrderMaker(Integer billType, Long saleId, Long orgId, Long tenantId) {
        if (saleId == null || billType == null) {
            return null;
        }
        // 1. 获取物流制单配置（orderType=5）
        FollowerConfig config = followerConfigService.getBaseMapper()
                .selectByOrgIdAndOrderType(orgId, tenantId, 5);
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.info("物流制单配置未开启，跳过分配 orgId={}", orgId);
            return null;
        }

        // 2. 尝试销售分配规则（优先级最高）
        if (Objects.equals(config.getSalesAllocationRule(), 1)) {
            Long salesAllocatedUserId = allocateBySalesRule(billType, saleId, orgId);
            if (salesAllocatedUserId != null && !followerUserService.isUserDisabled(salesAllocatedUserId, orgId)) {
                log.info("销售分配规则结果: userId={}, billType={}, saleId={}", salesAllocatedUserId, billType, saleId);
                return salesAllocatedUserId;
            }
            log.info("销售分配规则未命中或制单人已禁用，进入后续规则 billType={}, saleId={}", billType, saleId);
        }

        // 3. 获取可用物流制单人员列表
        List<FollowerConfigUser> logisticsUsers = followerConfigUserService.getUsersByConfigId(config.getId());
        if (CollUtil.isEmpty(logisticsUsers)) {
            log.warn("物流制单人员清单为空 orgId={}", orgId);
            return getManagerUserIdIfEnabled(config);
        }

        List<Long> followerUserIds = logisticsUsers.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList());

        // 过滤禁用用户，保持配置中的添加顺序
        List<Long> availableUserIds = followerUserService.filterUserEnabled(followerUserIds);
        if (CollUtil.isEmpty(availableUserIds)) {
            log.warn("无可用物流制单人员，指派给管理人员 orgId={}", orgId);
            return getManagerUserIdIfEnabled(config);
        }

        // 4. 执行分配规则（轮流/空闲/定向）
        SaleOrderCommonInfoRespVo saleOrderCommonInfo = followerAllocationMapper.selectSaleOrderCommonInfo(saleId);
        Integer ruleType = config.getAllocationRuleType();

        // 根据单据类型确定空闲分配的统计逻辑
        BiFunction<List<Long>, FollowerConfig, List<Map<String, Object>>> idleCountFunction;
        if (Objects.equals(billType, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue())) {
            // 报关单证：统计最近30天“未完成”状态报关单证的制单人数量
            idleCountFunction = (userIds, cfg) -> followerAllocationMapper.selectUnfinishedCustomsDocCount(userIds, orgId, 30);
        } else {
            // 出运计划单及其他：统计出运计划单数量
            idleCountFunction = (userIds, cfg) -> followerAllocationMapper.selectShipmentOrderCount(userIds, orgId, 30);
        }

        Long allocatedUserId = executeAllocationByRuleType(config, availableUserIds, ruleType,
                // 定向分配匹配逻辑：物流制单场景匹配制单人/部门
                (rule, targetIds) -> matchDirectRuleForFollower(rule, targetIds,
                        saleOrderCommonInfo != null ? saleOrderCommonInfo.getPreparedBy() : null,
                        saleOrderCommonInfo != null ? saleOrderCommonInfo.getDeptId() : null),
                // 空闲分配统计逻辑：根据单据类型动态选择
                idleCountFunction,
                orgId);

        // 5. 如果分配失败，指派给管理人员
        if (allocatedUserId == null) {
            log.info("物流制单分配规则未匹配，尝试指派给管理人员 orgId={}", orgId);
            allocatedUserId = getManagerUserIdIfEnabled(config);
        }

        return allocatedUserId;
    }

    /**
     * 销售分配规则：根据单据类型执行不同的制单人查询流程
     * <p>
     * 流程一（出运计划单）：先查出运计划单制单人，再查报关单证制单人
     * 流程二（报关单证）：先查报关单证制单人，再查出运计划单制单人
     *
     * @param billType 单据类型
     * @param saleId   销售订单ID
     * @param orgId    组织ID
     * @return 制单人ID，未找到返回null
     */
    private Long allocateBySalesRule(Integer billType, Long saleId, Long orgId) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            // 流程一：出运计划单制单人分配
            return allocateBySalesRuleForShipmentPlan(saleId, orgId);
        } else if (Objects.equals(billType, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue())) {
            // 流程二：报关单证制单人分配
            return allocateBySalesRuleForCustomsDoc(saleId, orgId);
        }
        return null;
    }

    /**
     * 流程一：出运计划单制单人分配流程
     * 1. 查询销售订单最近一次出运计划单的制单人
     * 2. 若不可用，查询销售订单最近一次报关单证的制单人
     *
     * @param saleId 销售订单ID
     * @param orgId  组织ID
     * @return 制单人ID
     */
    private Long allocateBySalesRuleForShipmentPlan(Long saleId, Long orgId) {
        // 第一步：查询最近一次出运计划单的制单人
        Long shipmentCreator = followerAllocationMapper.selectLastShipmentPlanCreatorBySaleId(saleId, orgId);
        if (shipmentCreator != null && !followerUserService.isUserDisabled(shipmentCreator, orgId)) {
            log.info("出运计划单制单人分配: userId={}, saleId={}", shipmentCreator, saleId);
            return shipmentCreator;
        }
        // 第二步：查询最近一次报关单证的制单人
        Long customsCreator = followerAllocationMapper.selectLastCustomsDocCreatorBySaleId(saleId, orgId);
        if (customsCreator != null && !followerUserService.isUserDisabled(customsCreator, orgId)) {
            log.info("报关单证制单人分配(出运计划流程): userId={}, saleId={}", customsCreator, saleId);
            return customsCreator;
        }
        log.info("销售分配规则未找到可用制单人 saleId={}", saleId);
        return null;
    }

    /**
     * 流程二：报关单证制单人分配流程
     * 1. 查询销售订单最近一次报关单证的制单人
     * 2. 若不可用，查询销售订单最近一次出运计划单的制单人
     *
     * @param saleId 销售订单ID
     * @param orgId  组织ID
     * @return 制单人ID
     */
    private Long allocateBySalesRuleForCustomsDoc(Long saleId, Long orgId) {
        // 第一步：查询最近一次报关单证的制单人
        Long customsCreator = followerAllocationMapper.selectLastCustomsDocCreatorBySaleId(saleId, orgId);
        if (customsCreator != null && !followerUserService.isUserDisabled(customsCreator, orgId)) {
            log.info("报关单证制单人分配: userId={}, saleId={}", customsCreator, saleId);
            return customsCreator;
        }
        // 第二步：查询最近一次出运计划单的制单人
        Long shipmentCreator = followerAllocationMapper.selectLastShipmentPlanCreatorBySaleId(saleId, orgId);
        if (shipmentCreator != null && !followerUserService.isUserDisabled(shipmentCreator, orgId)) {
            log.info("出运计划单制单人分配(报关单证流程): userId={}, saleId={}", shipmentCreator, saleId);
            return shipmentCreator;
        }
        log.info("销售分配规则未找到可用制单人 saleId={}", saleId);
        return null;
    }

    private void batchAllocationByRule(List<Long> supplierIds,
                                       Long orgId,
                                       FollowerConfig config,
                                       SaleOrderCommonInfoRespVo saleOrderCommonInfo,
                                       List<Long> availableUserIds,
                                       Map<Long, Long> result,
                                       Long managerUserIdIfEnabled) {
        Integer ruleType = config.getAllocationRuleType();

        if (FollowerAllocationRuleTypeEnum.DIRECT.getCode().equals(ruleType)) {
            allocateByDirectBatch(supplierIds, config, saleOrderCommonInfo, availableUserIds, result, managerUserIdIfEnabled);
        } else if (FollowerAllocationRuleTypeEnum.IDLE.getCode().equals(ruleType)) {
            allocateByIdleBatch(supplierIds, orgId, availableUserIds, result);
        } else if (FollowerAllocationRuleTypeEnum.ROTATION.getCode().equals(ruleType)) {
            allocateByRotationBatch(supplierIds, config, availableUserIds, result);
        }
    }

    // ==================== 定向分配批量 ====================

    /**
     * 按照定向规则批量分配供应商跟进人
     * <p>
     * 根据销售订单信息和配置匹配定向规则，将供应商批量分配给符合条件的跟进人。
     * 如果未找到匹配的定向规则或规则中没有有效的跟进人，则分配给管理员（如果启用）。
     * 分配采用轮询方式，从上次分配的索引位置继续，确保负载均衡。
     * </p>
     *
     * @param supplierIds            待分配的供应商ID列表
     * @param config                 跟进人配置对象，包含定向规则等信息
     * @param saleOrderCommonInfo    销售订单公共信息，用于匹配定向规则（如制单人、部门等）
     * @param availableUserIds       当前可用的用户ID列表，用于筛选有效的跟进人
     * @param result                 分配结果Map，key为供应商ID，value为分配的跟进人ID
     * @param managerUserIdIfEnabled 管理员用户ID，当无匹配规则或无有效跟进人时的默认分配对象
     */
    private void allocateByDirectBatch(List<Long> supplierIds,
                                       FollowerConfig config,
                                       SaleOrderCommonInfoRespVo saleOrderCommonInfo,
                                       List<Long> availableUserIds,
                                       Map<Long, Long> result,
                                       Long managerUserIdIfEnabled) {
        // 查找匹配的定向规则
        FollowerDirectRule matchedRule = findMatchedDirectRule(config, saleOrderCommonInfo);
        if (matchedRule == null) {
            supplierIds.forEach(supplierId -> result.put(supplierId, managerUserIdIfEnabled));
            return;
        }

        // 获取规则中有效的跟进人列表
        List<Long> validUserIds = getValidUserIdsForRule(matchedRule, availableUserIds);
        validUserIds = followerUserService.filterUserEnabled(validUserIds);
        if (CollUtil.isEmpty(validUserIds)) {
            supplierIds.forEach(supplierId -> result.put(supplierId, managerUserIdIfEnabled));
            return;
        }

        // 计算起始索引并更新最终分配索引
        int currentIndex = calcStartIndex(matchedRule, validUserIds.size());
        setRuleAllocationIndex(matchedRule, (currentIndex + supplierIds.size()) % validUserIds.size());
        setRuleAllocationTime(matchedRule, new Date());

        // 按顺序为每个供应商分配制单人
        for (Long supplierId : supplierIds) {
            currentIndex = wrapIndex(currentIndex, validUserIds.size());
            result.put(supplierId, validUserIds.get(currentIndex));
            currentIndex++;
        }

    }


    private FollowerDirectRule findMatchedDirectRule(FollowerConfig config,
                                                     SaleOrderCommonInfoRespVo saleOrderCommonInfo) {
        List<FollowerDirectRule> rules = followerDirectRuleService.getRulesByConfigId(config.getId());
        if (CollUtil.isEmpty(rules)) {
            return null;
        }

        Long saleMakerId = saleOrderCommonInfo.getPreparedBy();
        Long saleDeptId = saleOrderCommonInfo.getDeptId();

        for (FollowerDirectRule rule : rules) {
            List<Long> targetIds = JSONUtil.toList(rule.getTargetIds(), Long.class);
            if (CollUtil.isEmpty(targetIds)) {
                continue;
            }

            boolean isMatch = matchDirectRule(rule, targetIds, saleMakerId, saleDeptId);
            if (isMatch) {
                return rule;
            }
        }
        return null;
    }

    private boolean matchDirectRule(FollowerDirectRule rule, List<Long> targetIds, Long saleMakerId, Long saleDeptId) {
        if (FollowerDirectRuleTargetTypeEnum.USER.getCode().equals(rule.getTargetType())) {
            return targetIds.contains(saleMakerId);
        } else if (FollowerDirectRuleTargetTypeEnum.DEPT.getCode().equals(rule.getTargetType())) {
            return targetIds.contains(saleDeptId);
        }
        return false;
    }

    private List<Long> getValidUserIdsForRule(FollowerDirectRule rule, List<Long> availableUserIds) {
        List<Long> ruleUserIds = JSONUtil.toList(rule.getFollowerIds(), Long.class);
        return ruleUserIds.stream()
                .filter(availableUserIds::contains)
                .collect(Collectors.toList());
    }

    // ==================== 空闲分配批量 ====================

    private void allocateByIdleBatch(List<Long> supplierIds,
                                     Long orgId,
                                     List<Long> availableUserIds,
                                     Map<Long, Long> result) {
        Map<Long, Integer> userOrderCountMap = buildOrderCountMap(availableUserIds, orgId);

        for (Long supplierId : supplierIds) {
            Long allocatedUserId = findMinCountUser(userOrderCountMap, availableUserIds);
            if (allocatedUserId != null) {
                userOrderCountMap.put(allocatedUserId, userOrderCountMap.get(allocatedUserId) + 1);
            }
            result.put(supplierId, allocatedUserId);
        }
    }

    private Map<Long, Integer> buildOrderCountMap(List<Long> availableUserIds, Long orgId) {
        List<Map<String, Object>> orderCountList = followerAllocationMapper.selectPurchaseOrderCount(
                availableUserIds, orgId, 30);

        Map<Long, Integer> userOrderCountMap = new HashMap<>();
        if (CollUtil.isNotEmpty(orderCountList)) {
            for (Map<String, Object> row : orderCountList) {
                Long userId = ((Number) row.get("followerId")).longValue();
                Integer count = ((Number) row.get("orderCount")).intValue();
                userOrderCountMap.put(userId, count);
            }
        }
        for (Long userId : availableUserIds) {
            userOrderCountMap.putIfAbsent(userId, 0);
        }
        return userOrderCountMap;
    }

    private Long findMinCountUser(Map<Long, Integer> userOrderCountMap, List<Long> availableUserIds) {
        int minCount = Integer.MAX_VALUE;
        Long minCountUserId = null;

        for (Long userId : availableUserIds) {
            int count = userOrderCountMap.getOrDefault(userId, 0);
            if (count < minCount) {
                minCount = count;
                minCountUserId = userId;
            }
        }
        return minCountUserId != null ? minCountUserId : availableUserIds.get(0);
    }

    // ==================== 轮流分配批量 ====================

    private void allocateByRotationBatch(List<Long> supplierIds,
                                         FollowerConfig config,
                                         List<Long> availableUserIds,
                                         Map<Long, Long> result) {
        int currentIndex = calcStartIndex(config, availableUserIds.size());
        setConfigAllocationIndex(config, (currentIndex + supplierIds.size()) % availableUserIds.size());
        setConfigAllocationTime(config, new Date());

        for (Long supplierId : supplierIds) {
            currentIndex = wrapIndex(currentIndex, availableUserIds.size());
            result.put(supplierId, availableUserIds.get(currentIndex));
            currentIndex++;
        }

    }

    // ==================== 公共索引计算 ====================

    private int calcStartIndex(FollowerConfig config, int size) {
        Integer lastIndex = getConfigAllocationIndex(config);
        Date lastTime = getConfigAllocationTime(config);
        return calcStartIndex(lastIndex, lastTime, size);
    }

    private int calcStartIndex(FollowerDirectRule rule, int size) {
        Integer lastIndex = getRuleAllocationIndex(rule);
        Date lastTime = getRuleAllocationTime(rule);
        return calcStartIndex(lastIndex, lastTime, size);
    }

    private int calcStartIndex(Integer lastIndex, Date lastTime, int size) {
        if (lastIndex == null || lastTime == null) {
            return 0;
        }
        long daysDiff = (System.currentTimeMillis() - lastTime.getTime()) / (1000 * 60 * 60 * 24);
        if (lastIndex > size - 1 || daysDiff > 30) {
            return 0;
        }
        return lastIndex;
    }

    private int wrapIndex(int currentIndex, int size) {
        return currentIndex > size - 1 ? 0 : currentIndex;
    }


    // ==================== 4. 公共分配算法（提取复用） ====================

    /**
     * 通用：根据规则类型执行分配
     * 抽象轮流/空闲/定向三种分配策略，通过函数式接口传入业务特定的匹配和统计逻辑
     *
     * @param config              配置
     * @param availableUserIds    可用用户ID列表
     * @param ruleType            规则类型
     * @param directMatchFunction 定向规则匹配函数 (rule, targetIds) -> boolean
     * @param idleCountFunction   空闲分配统计函数 (userIds, config) -> List<Map<< followerId, orderCount >>
     * @param orgId               组织ID
     * @return 分配的用户ID
     */
    private Long executeAllocationByRuleType(FollowerConfig config,
                                             List<Long> availableUserIds,
                                             Integer ruleType,
                                             BiFunction<FollowerDirectRule, List<Long>, Boolean> directMatchFunction,
                                             BiFunction<List<Long>, FollowerConfig, List<Map<String, Object>>> idleCountFunction,
                                             Long orgId) {
        if (FollowerAllocationRuleTypeEnum.ROTATION.getCode().equals(ruleType)) {
            return allocateByRotation(config, availableUserIds);
        } else if (FollowerAllocationRuleTypeEnum.IDLE.getCode().equals(ruleType)) {
            return allocateByIdle(config, availableUserIds, idleCountFunction, orgId);
        } else if (FollowerAllocationRuleTypeEnum.DIRECT.getCode().equals(ruleType)) {
            return allocateByDirect(config, availableUserIds, directMatchFunction, orgId);
        }
        return null;
    }

    /**
     * 通用：轮流分配
     * 按照顺序依次指派，首尾衔接，分配记忆保存30天
     *
     * @param config           配置
     * @param availableUserIds 可用用户ID列表（按配置中的添加顺序）
     * @return 分配的用户ID
     */
    protected Long allocateByRotation(FollowerConfig config, List<Long> availableUserIds) {
        // 从 Redis 读取上次分配序号和时间
        Integer lastIndex = getConfigAllocationIndex(config);
        Date lastTime = getConfigAllocationTime(config);

        int startIndex = 0;
        if (lastIndex != null && lastTime != null) {
            long daysDiff = (System.currentTimeMillis() - lastTime.getTime()) / (1000 * 60 * 60 * 24);
            if (lastIndex <= availableUserIds.size() - 1 && daysDiff <= 30) {
                startIndex = lastIndex;
            }
        }

        // 计算本次分配的序号
        int currentIndex = startIndex % availableUserIds.size();
        Long allocatedUserId = availableUserIds.get(currentIndex);

        // 更新序号和时间到 Redis（下次分配从下一个位置开始）
        setConfigAllocationIndex(config, currentIndex + 1);
        setConfigAllocationTime(config, new Date());

        log.info("轮流分配结果: userId={}, index={}/{}", allocatedUserId, currentIndex, availableUserIds.size());
        return allocatedUserId;
    }

    /**
     * 通用：空闲分配
     * 统计时间窗口内订单数量，自动指派给负责单量最少的人员
     *
     * @param config           配置
     * @param availableUserIds 可用用户ID列表
     * @param countFunction    统计函数，返回 List<Map<String, Object>> 包含 followerId 和 orderCount
     * @param orgId            组织ID
     * @return 分配的用户ID
     */
    protected Long allocateByIdle(FollowerConfig config,
                                  List<Long> availableUserIds,
                                  BiFunction<List<Long>, FollowerConfig, List<Map<String, Object>>> countFunction,
                                  Long orgId) {
        // 通过函数式接口获取统计数据（业务特定）
        List<Map<String, Object>> orderCountList = countFunction.apply(availableUserIds, config);

        // 构建用户ID -> 订单数量映射
        Map<Long, Integer> userOrderCountMap = new HashMap<>();
        if (CollUtil.isNotEmpty(orderCountList)) {
            for (Map<String, Object> row : orderCountList) {
                Long userId = ((Number) row.get("followerId")).longValue();
                Integer count = ((Number) row.get("orderCount")).intValue();
                userOrderCountMap.put(userId, count);
            }
        }

        // 没有分配记录的用户，订单数量为0
        for (Long userId : availableUserIds) {
            userOrderCountMap.putIfAbsent(userId, 0);
        }

        // 找到单量最少的用户（按配置中的添加顺序遍历，确保单量相同时取列表中靠前的）
        int minCount = Integer.MAX_VALUE;
        Long minCountUserId = null;

        for (Long userId : availableUserIds) {
            int count = userOrderCountMap.getOrDefault(userId, 0);
            if (count < minCount) {
                minCount = count;
                minCountUserId = userId;
            }
        }

        // 兜底：使用默认分配（列表第一个可用人员）
        if (minCountUserId == null) {
            minCountUserId = availableUserIds.get(0);
            log.info("空闲分配统计异常（单量一致），使用默认分配: userId={}", minCountUserId);
        } else {
            log.info("空闲分配结果: userId={}, orderCount={}", minCountUserId, minCount);
        }

        return minCountUserId;
    }

    /**
     * 通用：定向分配
     * 按优先级遍历规则，通过匹配函数判断是否命中
     *
     * @param config           配置
     * @param availableUserIds 可用用户ID列表
     * @param matchFunction    匹配函数 (rule, targetIds) -> boolean
     * @param orgId            组织ID
     * @return 分配的用户ID
     */
    protected Long allocateByDirect(FollowerConfig config,
                                    List<Long> availableUserIds,
                                    BiFunction<FollowerDirectRule, List<Long>, Boolean> matchFunction,
                                    Long orgId) {
        // 获取定向规则列表（已按priority排序）
        List<FollowerDirectRule> rules = followerDirectRuleService.getRulesByConfigId(config.getId());
        if (CollUtil.isEmpty(rules)) {
            log.info("定向分配规则为空");
            return null;
        }

        // 按优先级遍历规则
        for (FollowerDirectRule rule : rules) {
            List<Long> targetIds = JSONUtil.toList(rule.getTargetIds(), Long.class);
            if (CollUtil.isEmpty(targetIds)) {
                continue;
            }

            // 使用传入的匹配函数判断是否命中
            boolean matched = matchFunction.apply(rule, targetIds);

            if (matched) {
                // 规则匹配成功，从规则的用户中分配
                List<Long> ruleUserIds = JSONUtil.toList(rule.getFollowerIds(), Long.class);
                if (CollUtil.isEmpty(ruleUserIds)) {
                    continue;
                }

                ruleUserIds = followerUserService.filterUserEnabled(ruleUserIds);
                // 过滤禁用用户并取交集（必须在人员清单中且未被禁用）
                List<Long> validUserIds = ruleUserIds.stream()
                        .filter(availableUserIds::contains)
                        .collect(Collectors.toList());

                if (CollUtil.isEmpty(validUserIds)) {
                    log.info("定向规则人员全部禁用，尝试指派给管理人员 ruleId={}", rule.getId());
                    return getManagerUserIdIfEnabled(config);
                }

                // 多个用户时使用规则内轮流分配
                Long allocatedUserId = allocateByRuleRotation(rule, validUserIds);
                log.info("定向分配结果: ruleId={}, priority={}, userId={}", rule.getId(), rule.getPriority(), allocatedUserId);
                return allocatedUserId;
            }
        }

        log.info("定向分配未匹配到规则");
        return null;
    }

    /**
     * 通用：规则内轮流分配
     * 每个规则维护自己的分配记忆，30天过期
     *
     * @param rule             定向规则
     * @param availableUserIds 可用用户ID列表
     * @return 分配的用户ID
     */
    protected Long allocateByRuleRotation(FollowerDirectRule rule, List<Long> availableUserIds) {
        // 从 Redis 读取上次分配序号和时间
        Integer lastIndex = getRuleAllocationIndex(rule);
        Date lastTime = getRuleAllocationTime(rule);

        int startIndex = 0;
        if (lastIndex != null && lastTime != null) {
            long daysDiff = (System.currentTimeMillis() - lastTime.getTime()) / (1000 * 60 * 60 * 24);
            if (lastIndex <= availableUserIds.size() - 1 && daysDiff <= 30) {
                startIndex = lastIndex;
            }
        }

        // 计算本次分配的序号
        int currentIndex = startIndex % availableUserIds.size();
        Long allocatedUserId = availableUserIds.get(currentIndex);

        // 更新序号和时间到 Redis
        setRuleAllocationIndex(rule, currentIndex + 1);
        setRuleAllocationTime(rule, new Date());

        return allocatedUserId;
    }

    // ==================== 5. 业务特定匹配方法（TODO待实现） ====================

    /**
     * 跟单场景：定向规则匹配
     * 匹配制单人/部门
     */
    private Boolean matchDirectRuleForFollower(FollowerDirectRule rule, List<Long> targetIds, Long makerId, Long deptId) {
        if (FollowerDirectRuleTargetTypeEnum.USER.getCode().equals(rule.getTargetType())) {
            return targetIds.contains(makerId);
        } else if (FollowerDirectRuleTargetTypeEnum.DEPT.getCode().equals(rule.getTargetType())) {
            return targetIds.contains(deptId);
        }
        return false;
    }

    // ==================== 6. 业务特定查询方法 ====================

    /**
     * 询价支持分配
     * <p>
     * 执行逻辑：
     * 1. 查询销售订单是否有上游销售询价单
     * 2. 查询销售询价单关联的采购询价单的有效报价信息
     * 3. 报价人为单人则返回，多人则返回null（进入降级）
     */
    private Long allocateByInquirySupport(Long saleId, Integer saleType, List<Long> pdIds, Long orgId) {
        // 1. 通过 saleId 查询关联销售询价单的采购询价单，或者通过saleId查询关联的报价单所关联的销售询价单关联的采购询价单
        Long purInquiryId = followerAllocationMapper.queryPurInquiryIdBySaleId(saleId, saleType);
        if (purInquiryId == null) {
            log.info("询价支持分配：未找到关联的采购询价单 进入降级链 saleId={}", saleId);
            return null;
        }
        log.info("询价支持分配：找到采购询价单 saleId={} purInquiryId={}", saleId, purInquiryId);
        // 2. 根据询价单ID和产品ID获取采购未禁用报价人列表
        List<Long> purInquiryUserIds = followerAllocationMapper.queryPurInquiryUserIds(purInquiryId, pdIds);
        if (CollUtil.isEmpty(purInquiryUserIds)) {
            log.info("询价支持分配：未找到有效报价人，进入降级链 purInquiryId={}", purInquiryId);
            return null;
        }
        // 3. 如果报价人只有1个且未禁用，返回该用户ID
        if (purInquiryUserIds.size() == 1) {
            Long userId = purInquiryUserIds.get(0);
            if (!followerUserService.isUserDisabled(userId, orgId)) {
                log.info("询价支持分配成功：userId={}, purInquiryId={}", userId, purInquiryId);
                return userId;
            }
            log.info("询价支持分配失败：报价人已禁用 进入降级链 userId={}", userId);
        }
        // 如果报价人多个，（进入降级链）
        log.info("询价分配：报价人多个 purInquiryUserIds={}", purInquiryUserIds);
        return null;
    }

    /**
     * 分管分配
     */
    private void allocateBySupplierCharge(List<Long> supplierIds, Map<Long, Long> result) {
        if (supplierIds == null) {
            return;
        }
        Map<Long, List<Long>> chargeUserMap = bpChargeUserService.getEnabledChargeUsers(supplierIds);
        if (CollUtil.isEmpty(chargeUserMap)) {
            log.info("分管分配：所有供货商都未找到分管人 supplierIds={}", supplierIds);
            return;
        }
        supplierIds.forEach(supplierId -> {
            List<Long> chargeUserIds = chargeUserMap.get(supplierId);
            if (CollUtil.isNotEmpty(chargeUserIds)) {
                if (chargeUserIds.size() == 1) {
                    log.info("分管分配成功：supplierId={}, chargeUserIds={}", supplierId, chargeUserIds);
                    result.put(supplierId, chargeUserIds.get(0));
                    return;
                }
            }
            // 如果分管人为空或多个，（进入降级链）
            log.info("分管分配：未找到分管人或多个 supplierId={} userIds={}", supplierId, chargeUserIds);
        });
    }


    // ==================== 7. 原有复购分配（保持不变） ====================

    /**
     * 复购分配
     */
    public Long allocateByRepurchase(Long customerId, Long orgId, Long tenantId) {
        FollowerConfig config = followerConfigService.getBaseMapper().selectByOrgId(orgId, tenantId);
        return allocateByRepurchaseWithConfig(config, customerId, orgId, tenantId);
    }

    private Long allocateByRepurchaseWithConfig(FollowerConfig config, Long customerId, Long orgId, Long tenantId) {
        if (config == null || !Objects.equals(config.getRepurchaseRule(), 1)) {
            return null;
        }
        if (customerId == null) {
            return null;
        }
        Long lastFollowerId = followerAllocationMapper.selectLastFollowerByCustomerId(
                customerId, orgId, tenantId, config.getOrderType());
        if (lastFollowerId == null) {
            return null;
        }
        if (followerUserService.isUserDisabled(lastFollowerId, orgId)) {
            return null;
        }
        return lastFollowerId;
    }

    // ==================== 8. 序号越界检查（扩展支持多场景） ====================

    /**
     * 检查并处理人员变更时的序号越界问题
     * 扩展：支持传入规则列表，用于采购/供货场景的定向规则检查
     *
     * @param configId 配置ID
     * @param newSize  新的可用人员数量
     */
    public void checkAndResetAllocationIndex(Long configId, int newSize) {
        FollowerConfig config = followerConfigService.getById(configId);
        if (config == null) {
            return;
        }

        // 检查主配置的分配序号
        Integer lastIndex = getConfigAllocationIndex(config);
        if (lastIndex != null && lastIndex >= newSize) {
            setConfigAllocationIndex(config, 0);
            log.info("主配置分配序号越界，已重置为0 configId={}", configId);
        }

        // 检查定向规则的分配序号
        List<FollowerDirectRule> rules = followerDirectRuleService.getRulesByConfigId(configId);
        checkAndResetRuleAllocationIndex(rules);
    }

    /**
     * 检查定向规则的序号越界（公共提取）
     */
    protected void checkAndResetRuleAllocationIndex(List<FollowerDirectRule> rules) {
        if (CollUtil.isEmpty(rules)) {
            return;
        }
        for (FollowerDirectRule rule : rules) {
            List<Long> followerIds = JSONUtil.toList(rule.getFollowerIds(), Long.class);
            int currentSize = followerIds != null ? followerIds.size() : 0;

            Integer ruleLastIndex = getRuleAllocationIndex(rule);
            if (ruleLastIndex != null && ruleLastIndex >= currentSize) {
                setRuleAllocationIndex(rule, 0);
                log.info("定向规则分配序号越界，已重置为0 ruleId={}", rule.getId());
            }
        }
    }

    // ==================== 9. 通用辅助方法 ====================

    /**
     * 获取管理人员ID（仅在选项开启且人员有效时返回）
     */
    protected Long getManagerUserIdIfEnabled(FollowerConfig config) {
        if (!Objects.equals(config.getManagerUserEnabled(), 1)) {
            return null;
        }
        return followerUserService.isUserDisabled(config.getManagerUserId(), config.getOrgId())
                ? null : config.getManagerUserId();
    }

    // ==================== 10. Redis 通用方法（提取复用） ====================

    /**
     * 通用：获取配置的分配序号
     */
    protected Integer getConfigAllocationIndex(FollowerConfig config) {
        String key = RedisDataKeyEnum.FOLLOWER_ALLOCATION_INDEX.getRealKey(
                config.getTenantId(), config.getOrgId(), config.getId());
        Object value = RedisUtil.strGet(key);
        return value != null ? ((Number) value).intValue() : null;
    }

    protected void setConfigAllocationIndex(FollowerConfig config, int index) {
        String key = RedisDataKeyEnum.FOLLOWER_ALLOCATION_INDEX.getRealKey(
                config.getTenantId(), config.getOrgId(), config.getId());
        RedisUtil.strSet(key, index, RedisDataKeyEnum.FOLLOWER_ALLOCATION_INDEX.getExpire());
    }

    protected Date getConfigAllocationTime(FollowerConfig config) {
        String key = RedisDataKeyEnum.FOLLOWER_ALLOCATION_TIME.getRealKey(
                config.getTenantId(), config.getOrgId(), config.getId());
        Object value = RedisUtil.strGet(key);
        return value != null ? new Date(((Number) value).longValue()) : null;
    }

    protected void setConfigAllocationTime(FollowerConfig config, Date time) {
        String key = RedisDataKeyEnum.FOLLOWER_ALLOCATION_TIME.getRealKey(
                config.getTenantId(), config.getOrgId(), config.getId());
        RedisUtil.strSet(key, time.getTime(), RedisDataKeyEnum.FOLLOWER_ALLOCATION_TIME.getExpire());
    }

    protected Integer getRuleAllocationIndex(FollowerDirectRule rule) {
        String key = RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_INDEX.getRealKey(
                rule.getTenantId(), rule.getOrgId(), rule.getId());
        Object value = RedisUtil.strGet(key);
        return value != null ? ((Number) value).intValue() : null;
    }

    protected void setRuleAllocationIndex(FollowerDirectRule rule, int index) {
        String key = RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_INDEX.getRealKey(
                rule.getTenantId(), rule.getOrgId(), rule.getId());
        RedisUtil.strSet(key, index, RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_INDEX.getExpire());
    }

    protected Date getRuleAllocationTime(FollowerDirectRule rule) {
        String key = RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_TIME.getRealKey(
                rule.getTenantId(), rule.getOrgId(), rule.getId());
        Object value = RedisUtil.strGet(key);
        return value != null ? new Date(((Number) value).longValue()) : null;
    }

    protected void setRuleAllocationTime(FollowerDirectRule rule, Date time) {
        String key = RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_TIME.getRealKey(
                rule.getTenantId(), rule.getOrgId(), rule.getId());
        RedisUtil.strSet(key, time.getTime(), RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_TIME.getExpire());
    }
}
