package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 客户设置值服务类
 *
 * @author heyangyang
 * @since 2025-02-26
 */
@Service
@Slf4j
public class CrmValueCommonService {

    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;

    /**
     * 设置客户分管热
     *
     * @param customerList       客户集合
     * @param customerIdFunc     客户id信息获取
     * @param chargeUserNameFunc 设置客户分管人信息
     * @param <T>                客户信息
     */
    public <T> void setChargeUserName(List<T> customerList, ToLongFunction<T> customerIdFunc, BiConsumer<T, String> chargeUserNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }

        Set<Long> customerIds = customerList.stream()
                .mapToLong(customerIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        // 获取分管人信息
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        if (CollUtil.isEmpty(chargeUserList)) {
            return;
        }

        Map<Long, String> chanrgeUserMap = chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                Collectors.mapping(CrmChargeUserVo::getRealName, Collectors.joining(StrPool.COMMA))));
        // 设置分管人信息
        for (T t : customerList) {
            String chargeUserName = chanrgeUserMap.getOrDefault(customerIdFunc.applyAsLong(t), StringUtils.EMPTY);
            chargeUserNameFunc.accept(t, chargeUserName);
        }
    }

    /**
     * 设置客户所属部门信息
     *
     * @param customerList       客户集合
     * @param customerIdFunc     客户id
     * @param chargeDeptNameFunc 客户所属部门
     * @param <T>                客户信息
     */
    public <T> void setPrivateCustomerChargeDeptName(List<T> customerList, ToLongFunction<T> customerIdFunc, BiConsumer<T, String> chargeDeptNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }

        Set<Long> customerIds = customerList.stream()
                .mapToLong(customerIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        // 获取分管人信息
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        if (CollUtil.isEmpty(chargeUserList)) {
            return;
        }

        // 客户对应的用户信息
        Map<Long, Set<Long>> chanrgeUserIdMap = chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                Collectors.mapping(CrmChargeUserVo::getUserId, Collectors.toSet())));

        // 获取部门信息
        Set<Long> userIds = chargeUserList.stream().map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
        List<SysUserDeptRespVo> userDeptList = sysDeptService
                .getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);

        // 用户所属部门信息
        Map<Long, List<SysUserDeptRespVo>> userDeptMap = userDeptList.stream()
                .collect(Collectors.groupingBy(SysUserDeptRespVo::getUserId));

        for (T t : customerList) {
            Set<SysDept> depts = Sets.newHashSet();
            Set<Long> chargeUserIds = chanrgeUserIdMap.get(customerIdFunc.applyAsLong(t));
            for (Long chargeUserId : chargeUserIds) {
                List<SysUserDeptRespVo> sysUserDeptRespVos = userDeptMap.get(chargeUserId);
                if (CollUtil.isEmpty(sysUserDeptRespVos)) {
                    continue;
                }
                sysUserDeptRespVos.forEach(userDept -> depts.addAll(userDept.getDepts()));
            }

            String deptName = depts.stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA));
            chargeDeptNameFunc.accept(t, deptName);
        }
    }

    /**
     * 根据人员设置部门信息
     *
     * @param customerList       客户集合
     * @param userIdFunc         人员信息
     * @param chargeDeptNameFunc 设置部门信息
     */
    public <T> void setUserIdChargeDeptName(List<T> customerList, ToLongFunction<T> userIdFunc, BiConsumer<T, String> chargeDeptNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }
        Set<Long> userIds = customerList.stream()
                .mapToLong(userIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        // 获取部门信息
        List<SysUserDeptRespVo> userDeptList = sysDeptService
                .getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);

        // 用户所属部门信息
        Map<Long, SysUserDeptRespVo> userDeptMap = userDeptList.stream()
                .collect(Collectors.toMap(SysUserDeptRespVo::getUserId, Function.identity()));

        for (T t : customerList) {
            long userId = userIdFunc.applyAsLong(t);
            SysUserDeptRespVo sysUserDeptRespVo = userDeptMap.get(userId);
            if (sysUserDeptRespVo == null || CollUtil.isEmpty(sysUserDeptRespVo.getDepts())) {
                chargeDeptNameFunc.accept(t, StringUtils.EMPTY);
            }
            String deptName = sysUserDeptRespVo.getDepts().stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA));
            chargeDeptNameFunc.accept(t, deptName);
        }

    }


    /**
     * 设置客户国家名称
     *
     * @param customerList    客户集合
     * @param customerIdFunc  客户id信息
     * @param countryNameFunc 客户所属国家
     * @param <T>             客户信息
     */
    public <T> void setCountryName(List<T> customerList, ToLongFunction<T> customerIdFunc, BiConsumer<T, String> countryNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }
        Set<Long> customerIds = customerList.stream()
                .mapToLong(customerIdFunc)
                .boxed()
                .collect(Collectors.toSet());
        List<CrmCustomerDetail> details = crmCustomerDetailService.getCustomerDetailByCustomerIds(Lists.newArrayList(customerIds));
        Map<Long, String> detailMap = details.stream()
                .filter(detail -> StringUtils.isNotBlank(detail.getLangCountryName(UserLocaleContextHolder.getLocale().getLanguage())))
                .collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, c -> c.getLangCountryName(UserLocaleContextHolder.getLocale().getLanguage()), (key1, key2) -> key1));
        for (T t : customerList) {
            countryNameFunc.accept(t, detailMap.getOrDefault(customerIdFunc.applyAsLong(t), StringUtils.EMPTY));
        }
    }

    /**
     * 设置客户国家名称
     *
     * @param customerList       客户集合
     * @param customerStatusFunc 成交状态
     * @param dealStatusNameFunc 客户所属国家
     * @param <T>                客户信息
     */
    public <T> void setDealStatusName(List<T> customerList, Function<T, String> customerStatusFunc, BiConsumer<T, String> dealStatusNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }

        Map<String, String> resultMap = DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        for (T t : customerList) {
            dealStatusNameFunc.accept(t, resultMap.getOrDefault(customerStatusFunc.apply(t), StringUtils.EMPTY));
        }
    }

}
