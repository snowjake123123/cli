package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.SaleQuotaDeptMapper;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SaleQuotaDeptQueryService extends ServiceImpl<SaleQuotaDeptMapper, SaleQuotaDept> {
    @Resource
    private SaleQuotaCompanyService saleQuotaCompanyService;
    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;
    @Resource
    private SaleQuotaParamService saleQuotaParamService;
    @Resource
    private ReceivedDataService receivedDataService;
    @Resource
    private SaleOrderDataService saleOrderDataService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    private static final String CURRENT_DEPARTMENT = "SaleQuotaDeptQueryService.CURRENT_DEPARTMENT";
    @Resource
    private MessageSource messageSource;

    /**
     * 最新版本专用：构建多级树形+递归核算（支持无限层级）
     * 逻辑：先构建完整多级树形，再递归处理每个层级的「本部节点新增」和「目标/金额汇总」
     */
    public List<SaleQuotaDept> buildMultiLevelTreeAndCalculate(List<SaleQuotaDept> versionDepts,
                                                               Map<Long, SaleQuotaDept> sourceDeptMap) {
        // 1. 先构建完整的多级树形（父子→孙→曾孙...）
        List<SaleQuotaDept> rootNodes = buildMultiLevelDeptTree(versionDepts);
        // 2. 并行递归核算所有层级的父节点（从最底层子节点往上汇总）
        List<CompletableFuture<Void>> rootFutures = rootNodes.stream()
                .map(root -> CompletableFuture.runAsync(() ->
                        recursiveCalculateParentNode(root, sourceDeptMap), threadPoolTaskExecutor
                )).toList();
        // 等待所有子节点并行计算完成，再汇总当前节点数据
        CompletableFuture.allOf(rootFutures.toArray(new CompletableFuture[0])).join();
       /* // 2. 递归核算所有层级的父节点（从最底层子节点往上汇总）
        for (SaleQuotaDept root : rootNodes) {
            recursiveCalculateParentNode(root, sourceDeptMap);
        }*/
        rootNodes.sort(Comparator.comparingLong(SaleQuotaDept::getDeptId));
        return rootNodes;
    }

    /**
     * 递归处理单个节点：新增本部节点（如需）+ 目标/金额汇总
     * 适配多级结构：父→子→孙，每个非叶子节点都执行相同逻辑
     */
    private void recursiveCalculateParentNode(SaleQuotaDept currentNode,
                                              Map<Long, SaleQuotaDept> sourceDeptMap) {
        SaleQuotaDept sourceDept = sourceDeptMap.get(currentNode.getDeptId());
        // 终止条件：叶子节点处理（递归到最底层）
        if (Boolean.TRUE.equals(currentNode.getIsLeaf()) && CollUtil.isEmpty(currentNode.getChildren())) {
            // 未分配目标 = 旧版本部门业绩/挑战目标 - 人员业绩目标
            // 人员业绩目标：（自库中统计,排除离职/调岗/禁用员工/禁用部门的员工被禁用后的剩余几个月的业绩目标和挑战目标还有未分配业绩与挑战）将其计入未分配
            currentNode.setAllocatedQuota(sourceDept == null ? BigDecimal.ZERO : sourceDept.getPerformanceQuotaCal());
            currentNode.setUnassignedTaskQuota(AmountUtil.subtractSevenPlaces(currentNode.getPerformanceQuotaCal(),
                    currentNode.getAllocatedQuota()));
            currentNode.setAllocatedChallengeQuota(sourceDept == null ? BigDecimal.ZERO : sourceDept.getChallengeQuotaCal());
            currentNode.setUnassignedChallengeQuota(AmountUtil.subtractSevenPlaces(currentNode.getChallengeQuotaCal(),
                    currentNode.getAllocatedChallengeQuota()));
            currentNode.setChallengeFactor(AmountUtil.compareCalculationChallenge(
                    currentNode.getChallengeQuotaCal(), currentNode.getPerformanceQuotaCal()));
            currentNode.setLastYearOrderTotal(currentNode.getLastYearOrderTotal());
            currentNode.setLastYearReceiveTotal(currentNode.getLastYearReceiveTotal());
            return;
        }

        Long nodeDeptId = currentNode.getDeptId();
        if (nodeDeptId == null) {
            return;
        }

        // 1. 先并行递归处理子节点（从最底层开始核算，保证汇总准确性）
        if (currentNode.getChildren() != null && !currentNode.getChildren().isEmpty()) {
            List<CompletableFuture<Void>> rootFutures = currentNode.getChildren().stream()
                    .map(child -> CompletableFuture.runAsync(() ->
                            recursiveCalculateParentNode(child, sourceDeptMap), threadPoolTaskExecutor
                    )).toList();
            // 等待所有子节点并行计算完成，再汇总当前节点数据
            CompletableFuture.allOf(rootFutures.toArray(new CompletableFuture[0])).join();
//            for (SaleQuotaDept child : currentNode.getChildren()) {
//                recursiveCalculateParentNode(child, sourceDeptMap);
//            }

            currentNode.setChallengeQuotaDefault(currentNode.getChildren().stream().map(SaleQuotaDept::getChallengeQuotaDefault)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            currentNode.setPerformanceQuotaDefault(currentNode.getChildren().stream().map(SaleQuotaDept::getPerformanceQuotaDefault)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            // 父节点未分配目标计算：未分配目标 = 父节点业绩/挑战目标 - 子节点业绩/挑战目标和（排除已禁用子节点）
            BigDecimal allocatedQuota = currentNode.getChildren()
                    .stream()
                    .filter(c -> Objects.equals(EnableDisableEnum.ENABLE.getValue(), c.getDeptStatus()))
                    .map(SaleQuotaDept::getPerformanceQuotaCal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            currentNode.setAllocatedQuota(allocatedQuota);
            currentNode.setUnassignedTaskQuota(AmountUtil.subtractSevenPlaces(currentNode.getPerformanceQuotaCal(), allocatedQuota));
            BigDecimal allocatedChallengeQuota = currentNode.getChildren()
                    .stream()
                    .filter(c -> Objects.equals(EnableDisableEnum.ENABLE.getValue(), c.getDeptStatus()))
                    .map(SaleQuotaDept::getChallengeQuotaCal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            currentNode.setAllocatedChallengeQuota(allocatedChallengeQuota);
            currentNode.setUnassignedChallengeQuota(AmountUtil.subtract(currentNode.getChallengeQuotaCal(), allocatedChallengeQuota));
            currentNode.setChallengeFactor(AmountUtil.compareCalculationChallenge(
                    currentNode.getChallengeQuotaCal(), currentNode.getPerformanceQuotaCal()));
            // 金额=所有子节点（含本部）汇总
            calculateNodeAmount(currentNode);
            // 3. 子节点排序（保证层级结构稳定）
            currentNode.getChildren().sort(Comparator.comparingInt(dept -> Objects.equals(dept.getDeptId(), currentNode.getDeptId()) ? 0 : 1));
        }
    }

    /**
     * 核算节点金额（订单总额、实收总额）
     */
    private void calculateNodeAmount(SaleQuotaDept node) {
        if (node.getChildren() == null || node.getChildren().isEmpty()) {
            return;
        }

        // 汇总子节点订单总额
        BigDecimal totalOrder = node.getChildren().stream()
                .map(SaleQuotaDept::getLastYearOrderTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 汇总子节点实收总额
        BigDecimal totalReceive = node.getChildren().stream()
                .map(SaleQuotaDept::getLastYearReceiveTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 赋值给当前节点
        node.setLastYearOrderTotal(totalOrder);
        node.setLastYearReceiveTotal(totalReceive);
    }

    /**
     * 核心工具：构建多级部门树形（支持无限层级，父子→孙→曾孙...）
     */
    public List<SaleQuotaDept> buildMultiLevelDeptTree(List<SaleQuotaDept> deptQuotas) {
        if (deptQuotas.isEmpty()) {
            return Collections.emptyList();
        }

        // 构建映射：key=部门ID+是否叶子节点（如"100true"），value=部门实体
        Map<String, SaleQuotaDept> deptIdMap = deptQuotas.stream()
                .filter(dept -> dept.getDeptId() != null)
                .collect(Collectors.toMap(dept ->
                                "" + dept.getDeptId() + dept.getIsLeaf(),
                        dept -> dept,
                        (oldVal, newVal) -> newVal // 重复key取后者
                ));

        List<SaleQuotaDept> rootNodes = new ArrayList<>();
        String currentDepartment = messageSource.getMessage(CURRENT_DEPARTMENT, null, UserLocaleContextHolder.getLocale());
        // 遍历所有节点，建立多级父子关联
        for (SaleQuotaDept dept : deptQuotas) {
            Long parentId = dept.getParentId();

            // 根节点判定：父ID为null/0，或父节点不存在
            String parentKey = "" + parentId + "false";
            if (parentId == null || parentId == 0 || !deptIdMap.containsKey(parentKey)) {
                rootNodes.add(dept);
                continue;
            }
            if (Objects.equals(dept.getDeptId(), parentId)) {
                dept.setDeptName(currentDepartment);
            }

            // 找到父节点（必须是非叶子节点）
            SaleQuotaDept parentDept = deptIdMap.get(parentKey);
            if (parentDept.getChildren() == null) {
                parentDept.setChildren(new ArrayList<>());
            }
            parentDept.getChildren().add(dept);
        }

        return rootNodes;
    }

    public BaseResult<List<SaleQuotaDept>> queryList(Integer year, Long companyId, Boolean isEdit) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        // 若版本不为空，则获取当前版本公司目标id
        // 若版本为空，则无法获取公司目标id，人为当前还未设置公司目标,list为空
        if (Objects.isNull(companyId)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<SaleQuotaCompany> companies = saleQuotaCompanyService.list(new LambdaQueryWrapper<SaleQuotaCompany>()
                .eq(SaleQuotaCompany::getOrgId, orgId)
                .eq(SaleQuotaCompany::getYear, year)
                .orderByDesc(SaleQuotaCompany::getVersion)
                .orderByDesc(SaleQuotaCompany::getUpdateTime)
        );
        if (CollUtil.isEmpty(companies)) {
            throw new ServiceException(BusinessCenterErrorCode.COMPANY_TARGET_NOT_FOUND);
        }
        boolean isNewVs = Objects.equals(companies.get(0).getId(), companyId) || isEdit;
        List<SaleQuotaCompany> vsCompanies = companies.stream().filter(saleQuotaCompany ->
                Objects.equals(saleQuotaCompany.getId(), companyId)).toList();
        if (CollUtil.isEmpty(vsCompanies)) {
            throw new ServiceException(BusinessCenterErrorCode.COMPANY_TARGET_VERSION_NOT_FOUND);
        }
        // 根据版本拿到的公司目标，拉取当前版本存储部门目标
        List<SaleQuotaDept> deptQuoteFromDeptTable = baseMapper.queryList(companyId, year, isNewVs);
        if (!isNewVs) {
            //历史版本直接构建树结构返回
            // TODO: 2025/11/25  历史版本可能没有本部，需处理
            deptQuoteFromDeptTable.forEach(deptQuota -> {
                deptQuota.setPerformanceQuota(deptQuota.getPerformanceQuotaCal());
                deptQuota.setChallengeQuota(deptQuota.getChallengeQuotaCal());
            });
            return BaseResult.ofSuccess(buildMultiLevelDeptTree(deptQuoteFromDeptTable));
        }
        // 拉取目标系数数据以及统计目标
        List<SaleQuotaDept> sourceQuotaFromEmpTable = querySourceQuotaFromEmpTable(year, orgId);
        Map<Long, SaleQuotaDept> sourceQuotaFromEmpTableMap = sourceQuotaFromEmpTable.stream()
                .collect(Collectors.toMap(SaleQuotaDept::getDeptId, Function.identity()));
        Map<String, SaleQuotaDept> deptQuoteFromDeptTableMap = deptQuoteFromDeptTable.stream().collect(Collectors.toMap(s -> "" + s.getDeptId() + s.getIsLeaf(), Function.identity()));
        // 获取往年订单总额
        Map<Long, BigDecimal> saleAmountMap = saleOrderDataService.querySaleAmountGroupByDept(orgId, year - 1, null);
        // 获取往年实收总额
        Map<Long, BigDecimal> receivedAmountMap = receivedDataService.queryReceivedAmountGroupByDept(orgId, year - 1);
        return BaseResult.ofSuccess(buildTree(sourceQuotaFromEmpTableMap,
                deptQuoteFromDeptTableMap,
                saleAmountMap,
                receivedAmountMap));

    }

    private List<SaleQuotaDept> buildTree(Map<Long, SaleQuotaDept> sourceQuotaFromEmpTableMap,
                                          Map<String, SaleQuotaDept> deptQuoteFromDeptTableMap,
                                          Map<Long, BigDecimal> saleAmountMap,
                                          Map<Long, BigDecimal> receivedAmountMap) {
        List<SaleQuotaDept> allDeptQuotas = new ArrayList<>();
        // 处理源头数据：填充最新订单/实收金额
        for (Map.Entry<String, SaleQuotaDept> entry : deptQuoteFromDeptTableMap.entrySet()) {
            SaleQuotaDept value = entry.getValue();
//            SaleQuotaDept source = sourceQuotaFromEmpTableMap.get(value.getDeptId());
//            if (source != null) {
//                value.setDeptLeader(source.getDeptLeader());
//                value.setDeptStatus(source.getDeptStatus());
//                value.setLeaderName(source.getLeaderName());
//                // 非本部填充父部门ID
//                if (!Objects.equals(value.getDeptId(), value.getParentId())) {
//                    value.setDeptName(source.getDeptName());
//                    value.setParentId(source.getParentId());
//                }
//            }
            Long deptId = entry.getValue().getDeptId();
            // 填充最新订单、实收金额
            value.setLastYearOrderTotal(saleAmountMap.getOrDefault(deptId, BigDecimal.ZERO));
            value.setLastYearReceiveTotal(receivedAmountMap.getOrDefault(deptId, BigDecimal.ZERO));
            allDeptQuotas.add(value);
        }

        // 2.2 构建树形+核算目标数据（核心：新增本部节点、父节点汇总）
        return buildMultiLevelTreeAndCalculate(allDeptQuotas, sourceQuotaFromEmpTableMap);
    }

    private List<SaleQuotaDept> querySourceQuotaFromEmpTable(Integer year, Long orgId) {
        // 获取部门员工业绩目标、挑战目标
        return saleQuotaEmpService.queryQuotaGroupByDept(orgId, year);
    }

    public List<SaleQuotaDept> queryFirstDeptQuota(Long companyId) {
        return baseMapper.queryFirstDeptQuota(companyId);
    }

    public List<SaleQuotaDept> queryDeptTree(Long deptId, Long companyId) {
        return buildMultiLevelDeptTree(baseMapper.querySubList(deptId, companyId));
    }

}
