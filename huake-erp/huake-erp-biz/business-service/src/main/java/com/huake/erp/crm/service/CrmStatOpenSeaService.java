package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.CrmOpenStatSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerStatOpenPollRespVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 公海客户数据统计
 *
 * @author heyangyang
 * @since 2023-10-18
 */

@Service
public class CrmStatOpenSeaService {

    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmCustomerBaseMapper crmCustomerBaseMapper;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysUserService sysUserService;

    public List<Long> getOpenSeaCrmIds(List<Long> userIds) {
        // 获取组织id
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<Long> result = CollUtil.newArrayList();
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        CrmOpenStatSelVo crmOpenStatSelVo = new CrmOpenStatSelVo();
        crmOpenStatSelVo.setOrgId(orgId);
        crmOpenStatSelVo.setCustomerStatusList(Arrays.asList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                CustomerStatusEnum.PUBLIC.getValue(), CustomerStatusEnum.BLACK_LIST.getValue()));

        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, orgId);
        // 为null 表示 所有人看到的公海客户数是一致的
        if (Boolean.FALSE.equals(booleanValue)) {
            List<Long> openSeaCrmIds = crmCustomerBaseMapper.openSeaCrmIds(crmOpenStatSelVo);
            if (CollUtil.isNotEmpty(openSeaCrmIds)) {
                result.addAll(openSeaCrmIds);
            }
            return result;
        }
        // 黑名单以及客户池的数量
        crmOpenStatSelVo.setCustomerStatusList(Arrays.asList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                CustomerStatusEnum.BLACK_LIST.getValue()));
        List<Long> openSeaCrmIds = crmCustomerBaseMapper.openSeaCrmIds(crmOpenStatSelVo);
        if (CollUtil.isNotEmpty(openSeaCrmIds)) {
            result.addAll(openSeaCrmIds);
        }
        // 公海池客户数量获取
        // 获取当前用户所属部门信息
        List<SysUserDeptRespVo> userDepts =
                sysDeptService.getUserDeptByUserIds(orgId, new HashSet<>(userIds));
        Map<Long, List<SysDept>> userDeptMap =
                userDepts.stream().collect(
                        Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));

        // 获取所有部门
        List<OrgTreeNode> deptList = sysDeptService.getBaseMapper().deptTree(orgId).stream()
                .filter(dept -> Objects.equals(dept.getOrgId(), orgId))
                .toList();

        // 获取部门对应的人员信息
        List<SysUserDept> userDeptList = sysUserService.selectUserAndDept(orgId);

        // 获取公海客户以及对应的最后分管人信息
        List<CrmCustomerStatOpenPollRespVo> customerUserList = crmCustomerBaseMapper.selectOpenPollCustomer(orgId);
        Map<Long, List<CrmCustomerStatOpenPollRespVo>> customerUserMap =
                customerUserList.stream().collect(Collectors.groupingBy(CrmCustomerStatOpenPollRespVo::getCustomerId));

        // 根据人员比对客户分管人获取客户信息
        for (Map.Entry<Long, List<SysDept>> entry : userDeptMap.entrySet()) {
            // 当前人员的所属部门信息
            List<SysDept> deptTmpList = entry.getValue();
            List<Long> deptIdList = deptTmpList.stream().map(SysDept::getDeptId).toList();
            // 获取部门的子部门信息
            List<Long> userOwnerAllDeptIdList = getAllDept(deptIdList, deptList);
            // 根据所有部门获取部门对应的人员信息
            List<Long> allUserIdList = userDeptList.stream().filter(us -> userOwnerAllDeptIdList.contains(us.getDeptId()))
                    .map(SysUserDept::getUserId).toList();

            // 根据人员获取对应的客户数
            for (Map.Entry<Long, List<CrmCustomerStatOpenPollRespVo>> customerEntry : customerUserMap.entrySet()) {
                List<Long> customerUserIdList = customerEntry.getValue().stream()
                        .map(CrmCustomerStatOpenPollRespVo::getUserId).toList();
                if (CollUtil.containsAny(allUserIdList, customerUserIdList)) {
                    result.add(customerEntry.getKey());
                }
            }
        }
        return result;
    }

    /**
     * 获取用户可用的公海客户 (公海池/客户池/黑名单)
     *
     * @param userIds 用户id集合
     * @return 用户对应的公海池客户数 key:用户id  value:可以查看的公海客户数
     */
    public Map<Long, Long> customerOpenSeaStat(List<Long> userIds) {
        // 获取组织id
        Long orgId = SecurityUtil.getUser().getOrgId();
        Map<Long, Long> result = Maps.newHashMap();
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }

        CrmOpenStatSelVo crmOpenStatSelVo = new CrmOpenStatSelVo();
        crmOpenStatSelVo.setOrgId(orgId);
        crmOpenStatSelVo.setCustomerStatusList(Arrays.asList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                CustomerStatusEnum.PUBLIC.getValue(), CustomerStatusEnum.BLACK_LIST.getValue()));

        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, orgId);
        // 为null 表示 所有人看到的公海客户数是一致的
        if (Boolean.FALSE.equals(booleanValue)) {
            Long openSeaCount = crmCustomerBaseMapper.countOpenStat(crmOpenStatSelVo);
            for (Long userId : userIds) {
                result.put(userId, openSeaCount);
            }
            return result;
        }

        // 黑名单以及客户池的数量
        crmOpenStatSelVo.setCustomerStatusList(Arrays.asList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                CustomerStatusEnum.BLACK_LIST.getValue()));
        Long openSeaCount = crmCustomerBaseMapper.countOpenStat(crmOpenStatSelVo);

        // 公海池客户数量获取
        // 获取当前用户所属部门信息
        List<SysUserDeptRespVo> userDepts =
                sysDeptService.getUserDeptByUserIds(orgId, new HashSet<>(userIds));
        Map<Long, List<SysDept>> userDeptMap =
                userDepts.stream().collect(
                        Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));

        // 获取所有部门
        List<OrgTreeNode> deptList = sysDeptService.getBaseMapper().deptTree(orgId).stream()
                .filter(dept -> Objects.equals(dept.getOrgId(), orgId))
                .toList();

        // 获取部门对应的人员信息
        List<SysUserDept> userDeptList = sysUserService.selectUserAndDept(orgId);

        // 获取公海客户以及对应的最后分管人信息
        List<CrmCustomerStatOpenPollRespVo> customerUserList = crmCustomerBaseMapper.selectOpenPollCustomer(orgId);
        Map<Long, List<CrmCustomerStatOpenPollRespVo>> customerUserMap =
                customerUserList.stream().collect(Collectors.groupingBy(CrmCustomerStatOpenPollRespVo::getCustomerId));

        // 根据人员比对客户分管人获取客户信息
        for (Map.Entry<Long, List<SysDept>> entry : userDeptMap.entrySet()) {
            // 当前人员的所属部门信息
            List<SysDept> deptTmpList = entry.getValue();
            List<Long> deptIdList = deptTmpList.stream().map(SysDept::getDeptId).toList();
            // 获取部门的子部门信息
            List<Long> userOwnerAllDeptIdList = getAllDept(deptIdList, deptList);
            // 根据所有部门获取部门对应的人员信息
            List<Long> allUserIdList = userDeptList.stream().filter(us -> userOwnerAllDeptIdList.contains(us.getDeptId()))
                    .map(SysUserDept::getUserId).toList();
            Long count = 0L;
            // 根据人员获取对应的客户数
            for (Map.Entry<Long, List<CrmCustomerStatOpenPollRespVo>> customerEntry : customerUserMap.entrySet()) {
                List<Long> customerUserIdList = customerEntry.getValue().stream()
                        .map(CrmCustomerStatOpenPollRespVo::getUserId).toList();
                if (CollUtil.containsAny(allUserIdList, customerUserIdList)) {
                    count++;
                }
            }
            result.put(entry.getKey(), openSeaCount + count);
        }
        return result;
    }


    /**
     * 获取部门对应的所有子部门
     *
     * @param deptIdList 部门id集合
     * @param deptList   所有部门信息
     * @return 所有部门信息
     */
    private List<Long> getAllDept(List<Long> deptIdList, List<OrgTreeNode> deptList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return deptIdList;
        }

        // 获取子部门
        List<Long> childDeptIds = deptList.stream()
                .filter(dept -> deptIdList.contains(dept.getParentId()))
                .map(OrgTreeNode::getId).toList();

        // 判断是否存在不一样的部门信息
        if (CollUtil.isNotEmpty(childDeptIds) && !new HashSet<>(deptIdList).containsAll(childDeptIds)) {
            ArrayList<Long> deepList = Lists.newArrayList(deptIdList);
            deepList.addAll(childDeptIds);
            return getAllDept(deepList, deptList);
        }

        return deptIdList;
    }


}
