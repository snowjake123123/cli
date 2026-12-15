package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.SaleQuotaDeptMapper;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.business.vo.req.SaleQuotaCompanyUpsertVo;
import com.huake.erp.business.vo.req.SaleQuotaDeptReqVo;
import com.huake.erp.business.vo.req.SaleQuotaEmpPageReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptDetailVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
public class SaleQuotaDeptService extends ServiceImpl<SaleQuotaDeptMapper, SaleQuotaDept> {
    @Resource
    private SaleQuotaCompanyService saleQuotaCompanyService;
    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SaleQuotaEditRecordService saleQuotaEditRecordService;
    @Resource
    private ReceivedDataService receivedDataService;
    @Resource
    private SaleOrderDataService saleOrderDataService;

    /**
     * 核心：累加当前节点的所有子节点数据到自身
     */
    private static void calculateNodeSum(SaleQuotaDept parentDept) {
        // 初始化累加值为0（避免null）
        BigDecimal totalPerformanceDefault = BigDecimal.ZERO;
        BigDecimal totalChallengeDefault = BigDecimal.ZERO;
        BigDecimal totalLastYearOrder = BigDecimal.ZERO;
        BigDecimal totalLastYearReceive = BigDecimal.ZERO;
        BigDecimal allocatedQuota = BigDecimal.ZERO;
        BigDecimal allocatedChallengeQuota = BigDecimal.ZERO;

        // 遍历所有子节点，累加数据
        for (SaleQuotaDept child : parentDept.getChildren()) {
            totalPerformanceDefault = AmountUtil.addSevenPlaces(totalPerformanceDefault, child.getPerformanceQuotaDefault());
            totalChallengeDefault = AmountUtil.addSevenPlaces(totalChallengeDefault, child.getChallengeQuotaDefault());
            totalLastYearOrder = AmountUtil.addSevenPlaces(totalLastYearOrder, child.getLastYearOrderTotal());
            totalLastYearReceive = AmountUtil.addSevenPlaces(totalLastYearReceive, child.getLastYearReceiveTotal());
            allocatedQuota = AmountUtil.addSevenPlaces(allocatedQuota, child.getPerformanceQuotaCal());
            allocatedChallengeQuota = AmountUtil.addSevenPlaces(allocatedChallengeQuota, child.getChallengeQuotaCal());
        }

        // 更新当前节点的累加结果
        parentDept.setPerformanceQuotaDefault(totalPerformanceDefault);
        parentDept.setChallengeQuotaDefault(totalChallengeDefault);
        parentDept.setLastYearOrderTotal(totalLastYearOrder);
        parentDept.setLastYearReceiveTotal(totalLastYearReceive);
        parentDept.setChallengeFactor(AmountUtil.compareCalculationChallenge(parentDept.getChallengeQuotaCal(), parentDept.getPerformanceQuotaCal()));
        parentDept.setAllocatedQuota(allocatedQuota);
        parentDept.setUnassignedTaskQuota(AmountUtil
                .subtractSevenPlaces(parentDept.getPerformanceQuotaCal(), allocatedQuota));
        parentDept.setUnassignedChallengeQuota(AmountUtil
                .subtractSevenPlaces(parentDept.getChallengeQuotaCal(), allocatedChallengeQuota));
    }

    /**
     * 核心工具：构建多级部门树形（支持无限层级，父子→孙→曾孙...）,增加本部节点，适用于员工目标生成部门目标时使用
     */
    private List<SaleQuotaDept> buildDeptTreeWithHeadquartersByEmp(List<SaleQuotaDept> deptQuotas,
                                                                   List<SaleQuotaDept> versionQuotaDeptList) {
        if (deptQuotas.isEmpty()) {
            return Collections.emptyList();
        }

        // 构建映射：key=部门ID+是否叶子节点（如"100true"），value=部门实体
        Map<Long, SaleQuotaDept> deptIdMap = deptQuotas.stream().filter(dept -> dept.getDeptId() != null)
                .collect(Collectors.toMap(SaleQuotaDept::getDeptId, dept -> dept, (oldVal, newVal) -> newVal // 重复key取后者
                ));
        Map<String, SaleQuotaDept> versionQuotaDeptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(versionQuotaDeptList)) {
            versionQuotaDeptMap = versionQuotaDeptList.stream().filter(dept -> dept.getDeptId() != null)
                    .collect(Collectors.toMap(dept -> "" + dept.getDeptId() + dept.getIsLeaf(),
                            dept -> dept, (oldVal, newVal) -> newVal // 重复key取后者
                    ));
        }
        List<SaleQuotaDept> rootNodes = new ArrayList<>();

        buildTreeWithRecursiveSum(deptQuotas, deptIdMap, versionQuotaDeptMap, rootNodes);

        return rootNodes;
    }

    @NotNull
    private void transCompanyAndDept(List<SaleQuotaEmp> defaultEmps,
                                     Map<Long, List<SaleQuotaEmp>> defaultDeptMap,
                                     Map<Long, List<SaleQuotaEmp>> allocatedDeptMap,
                                     SaleQuotaCompanyUpsertVo companyQuota,
                                     List<SaleQuotaDept> versionQuotaDeptList,
                                     Map<Long, BigDecimal> saleAmountMap,
                                     Map<Long, BigDecimal> receivedAmountMap) {
        companyQuota.setTotalBaseQuota(defaultEmps.stream()
                .map(SaleQuotaEmp::getBaseQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        companyQuota.setTotalCostQuota(defaultEmps.stream()
                .map(SaleQuotaEmp::getCostQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        companyQuota.setTotalTaskQuota(defaultEmps.stream()
                .map(SaleQuotaEmp::getSalaryPerformanceQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        companyQuota.setLastYearReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receivedAmountMap.values()
                .stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)));
        companyQuota.setTotalPerformanceQuotaDefault(defaultEmps.stream()
                .map(SaleQuotaEmp::getPerformanceQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        companyQuota.setTotalChallengeQuotaDefault(defaultEmps.stream()
                .map(SaleQuotaEmp::getChallengeQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        companyQuota.setTotalPerformanceQuotaYoY(AmountUtil.compareCalculation(companyQuota.getTotalPerformanceQuotaCal(),
                companyQuota.getLastYearReceiveTotal()));
        // 2.1.2 构建部门目标数据
        List<SaleQuotaDept> empQuotaDepts = new ArrayList<>();
        Map<Long, SysDept> sysDeptMap = new HashMap<>();
        Set<Long> deptIds = new HashSet<>(defaultDeptMap.keySet());
        deptIds.addAll(allocatedDeptMap.keySet());
        if (CollUtil.isNotEmpty(deptIds)) {
            List<SysDept> parentDepts = sysDeptService.getParentDepts(new ArrayList<>(deptIds));
            sysDeptMap = parentDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (oldVal, newVal) -> newVal));
        }
        for (Long deptId : deptIds) {
            SaleQuotaDept deptQuota = new SaleQuotaDept();
            List<SaleQuotaEmp> deptDefaultEmps = defaultDeptMap.getOrDefault(deptId, Collections.emptyList());
            List<SaleQuotaEmp> deptAllocatedEmps = allocatedDeptMap.getOrDefault(deptId, Collections.emptyList());
            List<SaleQuotaEmp> sourceEmps = CollUtil.isNotEmpty(deptDefaultEmps) ? deptDefaultEmps : deptAllocatedEmps;
            SaleQuotaEmp emp = sourceEmps.get(0);
            deptQuota.setId(IdWorker.getId());
            deptQuota.setCompanyQuotaId(companyQuota.getId());
            deptQuota.setDeptId(deptId);
            deptQuota.setDeptName(emp.getDeptName());
            deptQuota.setParentId(emp.getParentId());
            deptQuota.setDeptLeader(emp.getDeptLeader());
            deptQuota.setDeptStatus(emp.getDeptStatus());
            // 填充最新订单、实收金额
            deptQuota.setLastYearOrderTotal(saleAmountMap.getOrDefault(deptId, BigDecimal.ZERO));
            deptQuota.setLastYearReceiveTotal(receivedAmountMap.getOrDefault(deptId, BigDecimal.ZERO));
            deptQuota.setPerformanceQuotaDefault(deptDefaultEmps.stream()
                    .map(SaleQuotaEmp::getPerformanceQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            deptQuota.setChallengeQuotaDefault(deptDefaultEmps.stream()
                    .map(SaleQuotaEmp::getChallengeQuota).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            deptQuota.setChallengeFactor(AmountUtil.compareCalculationChallenge(deptQuota.getChallengeQuotaCal(), deptQuota.getPerformanceQuotaCal()));
            deptQuota.setAllocatedQuota(deptAllocatedEmps.stream()
                    .map(SaleQuotaEmp::getPerformanceQuotaCal).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            deptQuota.setAllocatedChallengeQuota(deptAllocatedEmps.stream()
                    .map(SaleQuotaEmp::getChallengeQuotaCal).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            deptQuota.setIsLeaf(true);
            deptQuota.setHasEmp(true);
            if (sysDeptMap.containsKey(deptId)) {
                deptQuota.setParentId(sysDeptMap.get(deptId).getParentId());
            }
            empQuotaDepts.add(deptQuota);
        }
        for (Map.Entry<Long, SysDept> entry : sysDeptMap.entrySet()) {
            if (!deptIds.contains(entry.getKey())) {
                SaleQuotaDept deptQuota = new SaleQuotaDept();
                deptQuota.setId(IdWorker.getId());
                deptQuota.setCompanyQuotaId(companyQuota.getId());
                deptQuota.setDeptId(entry.getKey());
                deptQuota.setDeptName(entry.getValue().getDeptName());
                deptQuota.setParentId(entry.getValue().getParentId());
                deptQuota.setDeptLeader(entry.getValue().getDeptLeader());
                deptQuota.setDeptStatus(entry.getValue().getDeptStatus());
                deptQuota.setLastYearReceiveTotal(receivedAmountMap.getOrDefault(entry.getKey(), BigDecimal.ZERO));
                deptQuota.setLastYearOrderTotal(saleAmountMap.getOrDefault(entry.getKey(), BigDecimal.ZERO));
                deptQuota.setIsLeaf(true);
                empQuotaDepts.add(deptQuota);
            }
        }

        // 2.1.3 构建部门树
        companyQuota.setQuotaDeptList(buildDeptTreeWithHeadquartersByEmp(empQuotaDepts, versionQuotaDeptList));
        companyQuota.setUnassignedTaskQuota(AmountUtil.subtractSevenPlaces(companyQuota.getTotalPerformanceQuotaCal(),
                companyQuota.getQuotaDeptList().stream()
                        .map(SaleQuotaDept::getPerformanceQuotaCal)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)));
        companyQuota.setUnassignedChallengeQuota(AmountUtil.subtractSevenPlaces(companyQuota.getTotalChallengeQuotaCal(),
                companyQuota.getQuotaDeptList().stream()
                        .map(SaleQuotaDept::getChallengeQuotaCal)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private static void setVersionData(Map<String, SaleQuotaDept> versionQuotaDeptMap,
                                       SaleQuotaDept parentDept) {
        String rootKey = "" + parentDept.getDeptId() + Boolean.FALSE;
        String leafKey = "" + parentDept.getDeptId() + Boolean.TRUE;
        // 获取当前节点在版本目标中的总数据(自己作为父节点的数据)
        if (versionQuotaDeptMap.containsKey(rootKey)) {
            SaleQuotaDept versionDept = versionQuotaDeptMap.get(rootKey);
            parentDept.setPerformanceQuota(versionDept.getPerformanceQuota());
            parentDept.setChallengeQuota(versionDept.getChallengeQuota());
            return;
        }
        // 获取当前节点在版本目标中的本部/叶子数据
        if (versionQuotaDeptMap.containsKey(leafKey)) {
            SaleQuotaDept versionDept = versionQuotaDeptMap.get(leafKey);
            parentDept.setPerformanceQuota(versionDept.getPerformanceQuota());
            parentDept.setChallengeQuota(versionDept.getChallengeQuota());
        }
    }

    /**
     * 创建本部节点（复用父节点基础信息，名称拼接「本部」）
     */
    private SaleQuotaDept createHeadquartersNode(SaleQuotaDept parentDept) {
        SaleQuotaDept headquarters = new SaleQuotaDept();
        BeanUtil.copyProperties(parentDept, headquarters);
        headquarters.setDeptName(parentDept.getDeptName());
        headquarters.setIsLeaf(true);
        headquarters.setParentId(parentDept.getDeptId());
        return headquarters;
    }

    /**
     * 构建无限层级部门树形（含本部节点），并递归累加所有上层节点数据
     * 逻辑：1. 先构建完整树形（父子→孙→曾孙） 2. 从叶子节点向上递归累加数据到所有上层节点
     */
    private void buildTreeWithRecursiveSum(List<SaleQuotaDept> deptQuotas,
                                           Map<Long, SaleQuotaDept> deptIdMap,
                                           Map<String, SaleQuotaDept> versionQuotaDeptMap,
                                           List<SaleQuotaDept> rootNodes) {
        // 步骤1：构建完整无限层级树形（仅建立父子关联，不累加数据）
        buildCompleteTree(deptQuotas, deptIdMap, versionQuotaDeptMap, rootNodes);
        // 步骤2：并行递归累加数据（根节点层面并行，每个根节点内部子节点也并行）
//        List<CompletableFuture<Void>> rootFutures = rootNodes.stream()
//                .map(root -> CompletableFuture.runAsync(() -> {
//                                String rootKey = "" + root.getDeptId() + Boolean.FALSE;
//                                String leafKey = "" + root.getDeptId() + Boolean.TRUE;
//                                boolean needCal = !versionQuotaDeptMap.containsKey(leafKey) && !versionQuotaDeptMap.containsKey(rootKey);
//                                recursiveCalculateNodeSum(root, needCal);
//                        }, threadPoolTaskExecutor
//                )).toList();
//        // 等待所有根节点的并行计算完成
//        CompletableFuture.allOf(rootFutures.toArray(new CompletableFuture[0])).join();
        // 步骤2：从根节点开始，递归向下触发子节点数据累加（后序遍历：先子后父）
        for (SaleQuotaDept root : rootNodes) {
            recursiveCalculateNodeSum(root);
        }
    }

    /**
     * 步骤2：递归累加节点数据（后序遍历）
     * 逻辑：先递归累加所有子节点数据，再用子节点汇总数据更新当前节点
     */
    private void recursiveCalculateNodeSum(SaleQuotaDept currentNode) {
        // 终止条件：叶子节点（无children或children为空），无需累加（自身数据即为最终数据）
        if (currentNode.getChildren() == null || currentNode.getChildren().isEmpty()) {
            currentNode.setUnassignedChallengeQuota(AmountUtil
                    .subtractSevenPlaces(currentNode.getChallengeQuotaCal(), currentNode.getAllocatedChallengeQuota()));
            currentNode.setUnassignedTaskQuota(AmountUtil
                    .subtractSevenPlaces(currentNode.getPerformanceQuotaCal(), currentNode.getAllocatedQuota()));
            currentNode.setLastYearOrderTotal(currentNode.getLastYearOrderTotal());
            currentNode.setLastYearReceiveTotal(currentNode.getLastYearReceiveTotal());
            return;
        }

        // 1. 先递归处理所有子节点（从最底层叶子节点开始累加）
        for (SaleQuotaDept child : currentNode.getChildren()) {
            recursiveCalculateNodeSum(child);
        }
//        // 并行处理所有子节点的递归累加（每个子节点的计算独立，无依赖）
//        List<CompletableFuture<Void>> childFutures = currentNode.getChildren().stream()
//                .map(child -> CompletableFuture.runAsync(
//                        () -> recursiveCalculateNodeSum(child, needCal), // 子节点递归计算
//                        threadPoolTaskExecutor
//                )).toList();
//
//        // 等待所有子节点并行计算完成，再汇总当前节点数据
//        CompletableFuture.allOf(childFutures.toArray(new CompletableFuture[0])).join();

        // 2. 累加当前节点的所有子节点数据，更新自身
        calculateNodeSum(currentNode);
    }

    /**
     * 步骤1：构建完整无限层级树形（仅关联父子节点，不处理累加）
     */
    private void buildCompleteTree(List<SaleQuotaDept> deptQuotas,
                                   Map<Long, SaleQuotaDept> deptIdMap,
                                   Map<String, SaleQuotaDept> versionQuotaDeptMap,
                                   List<SaleQuotaDept> rootNodes) {
        for (SaleQuotaDept dept : deptQuotas) {
            Long parentId = dept.getParentId();

            // 根节点判定：父ID为null/0，或父节点不存在
            if (parentId == null || parentId == 0 || !deptIdMap.containsKey(parentId)) {
                setVersionData(versionQuotaDeptMap, dept);
                rootNodes.add(dept);
                continue;
            }
            // 找到父节点（支持无限层级关联）
            SaleQuotaDept parentDept = deptIdMap.get(parentId);
            if (parentDept.getChildren() == null) {
                parentDept.setChildren(new ArrayList<>());
                if (Boolean.TRUE.equals(parentDept.getHasEmp())) {
                    // 存在员工则添加本部节点（父节点首次关联子节点时创建）
                    SaleQuotaDept headquarters = createHeadquartersNode(parentDept);
                    parentDept.getChildren().add(headquarters);
                }
            }

            // 子节点标记为叶子，添加到父节点
            dept.setIsLeaf(true);
            setVersionData(versionQuotaDeptMap, dept);
            parentDept.getChildren().add(dept);
            parentDept.setIsLeaf(false); // 父节点设为非叶子
        }
    }

    /**
     * 从员工目标生成部门目标保存
     *
     * @param year        年份
     * @param user        当前用户
     * @param defaultEmps 全部有效参数计算出的年度默认目标
     */
    @Transactional(rollbackFor = Exception.class)
    public void empToDeptSave(Integer year, SecurityUserInfo user, List<SaleQuotaEmp> defaultEmps) {
        Long orgId = user.getOrgId();
        SaleQuotaCompany versionCompany = saleQuotaCompanyService.getBaseMapper()
                .selectOne(new LambdaQueryWrapper<SaleQuotaCompany>()
                        .eq(SaleQuotaCompany::getOrgId, orgId)
                        .eq(SaleQuotaCompany::getYear, year)
                        .orderByDesc(SaleQuotaCompany::getVersion)
                        .orderByDesc(SaleQuotaCompany::getUpdateTime)
                        .last("limit 1"));
        boolean isFirst = Objects.isNull(versionCompany);
        // 1. 查询公司所有员工年度目标
        List<SaleQuotaEmp> allocatedEmps = saleQuotaEmpService.getBaseMapper().queryQuota(orgId, year);
        Map<Long, List<SaleQuotaEmp>> defaultDeptMap = defaultEmps.stream()
                .collect(Collectors.groupingBy(SaleQuotaEmp::getDeptId));
        Map<Long, List<SaleQuotaEmp>> allocatedDeptMap = allocatedEmps.stream()
                .collect(Collectors.groupingBy(SaleQuotaEmp::getDeptId));
        // 获取往年订单总额
        Map<Long, BigDecimal> saleAmountMap = saleOrderDataService.querySaleAmountGroupByDept(orgId, year - 1, null);
        // 获取往年实收总额
        Map<Long, BigDecimal> receivedAmountMap = receivedDataService.queryReceivedAmountGroupByDept(orgId, year - 1);
        SaleQuotaCompanyUpsertVo companyQuota = new SaleQuotaCompanyUpsertVo();
        // 2. 组装数据
        // 2.1 第一次生成，直接组装数据
        if (isFirst) {
            // 构建公司目标数据
            companyQuota.setId(IdWorker.getId());
            companyQuota.setOrgId(orgId);
            companyQuota.setYear(year);
            transCompanyAndDept(defaultEmps, defaultDeptMap, allocatedDeptMap, companyQuota,
                    null, saleAmountMap, receivedAmountMap);
        } else {
            // 2.2 非第一次，需要参考历史版本
            // 获取历史版本部门数据
            List<SaleQuotaDept> versionQuotaDeptList = baseMapper.queryList(versionCompany.getId(), year, false);
            companyQuota.setOrgId(orgId);
            companyQuota.setYear(year);
            // 构建公司目标数据
            companyQuota.setId(versionCompany.getId());
            companyQuota.setTotalPerformanceQuota(versionCompany.getTotalPerformanceQuota());
            companyQuota.setTotalChallengeQuota(versionCompany.getTotalChallengeQuota());
            transCompanyAndDept(defaultEmps, defaultDeptMap, allocatedDeptMap, companyQuota,
                    versionQuotaDeptList, saleAmountMap, receivedAmountMap);
        }
        // 保存公司目标数据
        saleQuotaCompanyService.save(companyQuota);

    }


    public void saveOrUpdateTree(List<SaleQuotaDept> quotaDeptList,
                                 SaleQuotaCompany company,
                                 SecurityUserInfo user) {
        List<SaleQuotaDept> quotaDepts = new ArrayList<>();
        treeToList(quotaDeptList, quotaDepts, "");
        Date date = new Date();
        quotaDepts.forEach(quotaDept -> {
            quotaDept.setCompanyQuotaId(company.getId());
            quotaDept.setOrgId(user.getOrgId());
            quotaDept.setYear(company.getYear());
            quotaDept.setUpdateBy(user.getUserId());
            quotaDept.setUpdateTime(date);
            quotaDept.setId(IdWorker.getId());
            quotaDept.setCreateBy(user.getUserId());
            quotaDept.setCreateTime(date);
        });
        remove(new LambdaQueryWrapper<SaleQuotaDept>()
                .eq(SaleQuotaDept::getCompanyQuotaId, company.getId()));
        saveBatch(quotaDepts);
    }

    private void treeToList(List<SaleQuotaDept> quotaDeptList, List<SaleQuotaDept> quotaDepts, String parentName) {
        for (SaleQuotaDept quotaDept : quotaDeptList) {
            if (CollUtil.isEmpty(quotaDept.getChildren())) {
                if (Objects.equals(quotaDept.getDeptId(), quotaDept.getParentId())) {
                    quotaDept.setDeptName(parentName);
                }
                quotaDept.setIsLeaf(true);
                quotaDepts.add(quotaDept);
                continue;
            }

            treeToList(quotaDept.getChildren(), quotaDepts, quotaDept.getDeptName());
            quotaDept.setIsLeaf(false);
            quotaDepts.add(quotaDept);
        }
    }

    public List<Integer> getYearly() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<SaleQuotaDept> quotaDeptLambdaQueryWrapper =
                new LambdaQueryWrapper<SaleQuotaDept>().select(SaleQuotaDept::getYear)
                        .eq(SaleQuotaDept::getOrgId, orgId).groupBy(SaleQuotaDept::getYear);
        return list(quotaDeptLambdaQueryWrapper).stream().map(SaleQuotaDept::getYear).collect(Collectors.toList());
    }

    public SaleQuotaDeptDetailVo getSaleQuotaDept(SaleQuotaDeptReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        reqVo.setOrgId(user.getOrgId());
        SaleQuotaDeptDetailVo saleQuotaDeptDetailVo = new SaleQuotaDeptDetailVo();
        saleQuotaDeptDetailVo.setYear(reqVo.getYear());
        Long versionId = saleQuotaCompanyService.queryVersionId(reqVo.getYear());
        if (Objects.isNull(versionId)) {
            return saleQuotaDeptDetailVo;
        }
        reqVo.setCompanyId(versionId);
        SaleQuotaDept saleQuotaDept = baseMapper.getLastSaleQuotaDeptByDeptId(reqVo);
        if (Objects.isNull(saleQuotaDept)) {
            return saleQuotaDeptDetailVo;
        }
        BeanUtil.copyProperties(saleQuotaDept, saleQuotaDeptDetailVo);
        Long deptId = reqVo.getDeptId();
        Integer year = reqVo.getYear();
        // 查询该部门下所有的员工目标
        // 查询员工目标信息
        SaleQuotaEmpPageReqVo empPageReqVo = new SaleQuotaEmpPageReqVo();
        empPageReqVo.setYear(year);
        empPageReqVo.setType(SaleQuotaEmpType.Yearly.getType());
        empPageReqVo.setDeptIds(Collections.singletonList(deptId));
        empPageReqVo.setOrgId(reqVo.getOrgId());
        List<SaleQuotaEmpPageRespVo> empList = saleQuotaEmpService.getEmpList(empPageReqVo);
        if (CollUtil.isNotEmpty(empList)) {
            List<Long> userIds = empList.stream().map(SaleQuotaEmpPageRespVo::getUserId).collect(Collectors.toList());
            List<SaleQuotaInternalVo.DeptReceivedAmount> receivedData = receivedDataService.queryUserMonthReceivedAmount(year - 1,
                    userIds, Lists.newArrayList(deptId), user.getOrgId(), null, null);
            if (CollUtil.isNotEmpty(receivedData)) {
                Map<Long, BigDecimal> receivedAmountMap = receivedData.stream().collect(Collectors.groupingBy(SaleQuotaInternalVo.DeptReceivedAmount::getUserId,
                        Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount, BigDecimal::add)));
                for (SaleQuotaEmpPageRespVo saleQuotaEmpPageRespVo : empList) {
                    if (receivedAmountMap.containsKey(saleQuotaEmpPageRespVo.getUserId())) {
                        saleQuotaEmpPageRespVo.setLastYearReceiveTotal(receivedAmountMap.get(saleQuotaEmpPageRespVo.getUserId()));
                    }
                }
            }
            saleQuotaDeptDetailVo.setEmpList(empList);
        }
        return saleQuotaDeptDetailVo;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveSaleQuotaDept(SaleQuotaDeptDetailVo editVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 保存员工年度目标
        List<SaleQuotaEmpPageRespVo> saleQuotaEmpList = editVo.getEmpList();
        if (CollUtil.isNotEmpty(saleQuotaEmpList)) {
            List<Long> empIds = saleQuotaEmpList.stream().map(SaleQuotaEmpPageRespVo::getId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            Map<Long, Integer> empStatusMap = saleQuotaEmpService.list(new LambdaQueryWrapper<SaleQuotaEmp>()
                            .select(SaleQuotaEmp::getId, SaleQuotaEmp::getStatus)
                            .in(SaleQuotaEmp::getId, empIds)
                            .eq(SaleQuotaEmp::getOrgId, user.getOrgId())
                            .eq(SaleQuotaEmp::getYear, editVo.getYear())
                            .eq(SaleQuotaEmp::getType, SaleQuotaEmpType.Yearly.getType()))
                    .stream().collect(Collectors.toMap(SaleQuotaEmp::getId, SaleQuotaEmp::getStatus));
            // 查询部门下所有的员工月度目标
            List<SaleQuotaEmp> saleQuotaEmpMonthList = saleQuotaEmpService.getSaleQuotaEmpByDeptId(user.getOrgId(),
                    editVo.getYear(), SaleQuotaEmpType.Monthly, editVo.getDeptId());
            Map<Long, BigDecimal> saleQuotaEmpPermanceMap = new HashMap<>();
            if (CollUtil.isNotEmpty(saleQuotaEmpMonthList)) {
                saleQuotaEmpPermanceMap = saleQuotaEmpMonthList.stream()
                        .filter(saleQuotaEmp -> Objects.nonNull(saleQuotaEmp.getPerformanceQuotaCal()))
                        .collect(Collectors.groupingBy(SaleQuotaEmp::getUserId,
                                Collectors.reducing(BigDecimal.ZERO, SaleQuotaEmp::getPerformanceQuotaCal, BigDecimal::add)));
            }
            List<SaleQuotaEmp> saleQuotaEmpListToUpdate = new ArrayList<>();
            for (SaleQuotaEmpPageRespVo saleQuotaEmpPageRespVo : saleQuotaEmpList) {
                if (!Objects.equals(empStatusMap.get(saleQuotaEmpPageRespVo.getId()), 0)) {
                    continue;
                }
                SaleQuotaEmp saleQuotaEmp = new SaleQuotaEmp();
                saleQuotaEmp.setId(saleQuotaEmpPageRespVo.getId());
                saleQuotaEmp.setDeptId(saleQuotaEmpPageRespVo.getDeptId());
                saleQuotaEmp.setUserId(saleQuotaEmpPageRespVo.getUserId());
                saleQuotaEmp.setPerformanceQuotaConfirm(saleQuotaEmpPageRespVo.getPerformanceQuotaConfirm());
                saleQuotaEmp.setChallengeQuotaConfirm(saleQuotaEmpPageRespVo.getChallengeQuotaConfirm());
                saleQuotaEmp.setAllocatedQuota(saleQuotaEmpPageRespVo.getAllocatedQuota());
                saleQuotaEmp.setUpdateBy(user.getUserId());
                // 计算未分配目标
                if (saleQuotaEmpPermanceMap.containsKey(saleQuotaEmpPageRespVo.getUserId())) {
                    saleQuotaEmp.setUnassignedQuota(AmountUtil.subtractContainNull(saleQuotaEmp.getPerformanceQuotaCal(),
                            saleQuotaEmpPermanceMap.get(saleQuotaEmpPageRespVo.getUserId())));
                }
                saleQuotaEmpListToUpdate.add(saleQuotaEmp);
            }
            if (CollUtil.isNotEmpty(saleQuotaEmpListToUpdate)) {
                saleQuotaEditRecordService.insertYearRecord(saleQuotaEmpListToUpdate, editVo.getYear(), editVo.getDeptId());
                saleQuotaEmpService.getBaseMapper().batchUpdateQuotaByPrimaryKey(saleQuotaEmpListToUpdate);
            }
        }
        // 更新部门目标
        baseMapper.update(new LambdaUpdateWrapper<SaleQuotaDept>()
                .set(SaleQuotaDept::getAllocatedQuota, editVo.getAllocatedQuota())
                .set(SaleQuotaDept::getUnassignedTaskQuota, editVo.getUnassignedTaskQuota())
                .set(SaleQuotaDept::getUnassignedChallengeQuota, editVo.getUnassignedChallengeQuota())
                .eq(SaleQuotaDept::getId, editVo.getId()));
        return BaseResult.ofSuccess();
    }

    public Page<SaleQuotaDept> queryLeafs(SaleQuotaStatisticsReqVo pageVO, Long versionId) {
        return baseMapper.queryLeafs(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), pageVO, versionId);
    }

    public List<SaleQuotaDept> queryLatestPerYearDeptQuotaList(List<Long> deptIds, Long versionId) {
        return baseMapper.queryLatestPerYearDeptQuotaList(deptIds, versionId);
    }

    public List<DeptIdName> getDeptDropdown(Integer year) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return saleQuotaEmpService.getDeptIdNameList(year, user.getOrgId());
    }

    public List<Long> querySubDeptIds(Long deptId, Long companyId) {
        return baseMapper.querySubDeptIds(deptId, companyId);
    }

    public List<SaleQuotaDept> querySubDepts(List<Long> deptIds, Long companyId) {
        if (CollUtil.isEmpty(deptIds)) {
            return new ArrayList<>();
        }
        return baseMapper.querySubDepts(deptIds, companyId);
    }

    public List<SaleQuotaDept> getParentDepts(List<Long> deptIds, Integer year) {
        if (CollUtil.isEmpty(deptIds)) {
            return new ArrayList<>();
        }
        Long versionId = saleQuotaCompanyService.queryVersionId(year);
        if (versionId == null) {
            return new ArrayList<>();
        }
        return baseMapper.getParentDepts(deptIds, year, versionId);
    }
}
