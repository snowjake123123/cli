package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.vo.req.app.CrmCustomerBaseFunnelRangeReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.app.CrmConflictPageAppRespVo;
import com.huake.erp.crm.vo.resp.app.CrmCustomerBaseAppRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import io.netty.util.internal.StringUtil;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 公用查询数据
 *
 * @author heyangyang
 * @since 2024-01-23
 */
@Service
public class CustomerCommonAppService {

    @Resource
    private CrmOpenPoolService crmOpenPoolService;

    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmChargeUserService crmChargeUserService;

    /**
     * 获取公海可查看用户id
     * 有值返回表示 查询返回值的数据
     * 没有值 表示查询全部
     */
    public List<Long> handlerSpecialOpenPoolCustomer() {
        // 设置公海可见范围
        List<Long> allDeptIds = crmOpenPoolService.getAllDeptIds();
        if (CollUtil.isNotEmpty(allDeptIds)) {
            return sysDeptService.getUserIdsByDeptIds(allDeptIds);
        }
        return Lists.newArrayList();
    }

    public List<Long> handlerSpecialOpenPoolCustomerDeptIds() {
        // 设置公海可见范围
        return crmOpenPoolService.getAllDeptIds();
    }

    /**
     * 设置客户筛选范围
     *
     * @return 客户的筛选范围
     */
    public CrmCustomerBaseFunnelRangeReqVo getRangeReqVo() {
        CrmCustomerBaseFunnelRangeReqVo rangeReqVo = new CrmCustomerBaseFunnelRangeReqVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        rangeReqVo.setUserId(user.getUserId());
        rangeReqVo.setOrgId(user.getOrgId());
        List<CurrUserMenuRespVo> menuList = user.getMenuList();

        // 全部客户标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(),
                PermissionPrefixConstants.CRM_PRIVATE_ALL))) {
            rangeReqVo.setAll(Boolean.TRUE);
            rangeReqVo.setQuery(Boolean.TRUE);
        }

        // 待跟进标识判断
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(),
                PermissionPrefixConstants.CRM_PRIVATE_FOLLOW))) {
            rangeReqVo.setFollowedUp(Boolean.TRUE);
            rangeReqVo.setQuery(Boolean.TRUE);
        }

        // 未成交客户标识判断
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(),
                PermissionPrefixConstants.CRM_PRIVATE_UNSETTLED))) {
            rangeReqVo.setUncompleted(Boolean.TRUE);
            rangeReqVo.setQuery(Boolean.TRUE);
        }

        // 成交客户标识判断
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(),
                PermissionPrefixConstants.CRM_PRIVATE_DEAL))) {
            rangeReqVo.setCompleted(Boolean.TRUE);
            rangeReqVo.setQuery(Boolean.TRUE);
        }

        // 重点客户标识判断
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(),
                PermissionPrefixConstants.CRM_PRIVATE_IMPORTANCE))) {
            rangeReqVo.setImportant(Boolean.TRUE);
            rangeReqVo.setQuery(Boolean.TRUE);
        }
        return rangeReqVo;
    }

    /**
     * 成交状态数据处理
     *
     * @param records 数据
     */
    public void setDealStatusName(List<? extends CrmCustomerBaseAppRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        Map<String, String> resultMap = DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        records.forEach(o -> o.setDealStatusName(resultMap.getOrDefault(o.getTraceStatus(), StringUtil.EMPTY_STRING)));
    }

    /**
     * 设置私海和公海得分管人
     *
     * @param records
     */
    public void setCrmChargeUser(List<CrmConflictPageAppRespVo> records) {
        // 私海+公海 分管人获取
        List<Long> ids = records.stream()
                .filter(r -> Arrays.asList(CustomerStatusEnum.NORMAL.getValue(),
                        CustomerStatusEnum.PUBLIC.getValue()).contains(r.getCustomerStatus()))
                .map(CrmConflictPageAppRespVo::getCustomerId)
                .toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap =
                crmChargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(ids)
                        .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        if (CollUtil.isNotEmpty(ids)) {
            records.forEach(o -> {
                        List<CrmChargeUserVo> list = crmChargeUserCustomIdMap.getOrDefault(o.getCustomerId(), new ArrayList<>())
                                .stream().filter(custom -> Objects.equals(custom.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                                .toList();
                        o.setChargeUsers(list);
                    }
            );
        }
        // 公海分管人设置
        for (CrmConflictPageAppRespVo r : records) {
            if (!Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), r.getCustomerStatus())) {
                continue;
            }
            List<CrmChargeUserVo> chargeUserList = crmChargeUserCustomIdMap.getOrDefault(r.getCustomerId(), new ArrayList<>());
            if (CollUtil.isEmpty(chargeUserList)) {
                continue;
            }

            List<CrmChargeUserVo> sortChargeUserList = chargeUserList
                    .stream().filter(CrmChargeUser::getLastPersonCharge).toList();
            if (CollUtil.isNotEmpty(sortChargeUserList)) {
                r.setChargeUsers(Collections.singletonList(sortChargeUserList.get(NumberConstants.ZERO)));
            }
        }
    }

    /*    *//**
     * 缓存数据处理
     *
     * @param records 数据
     *//*
    public void handlerCustomerCache(List<? extends CrmCustomerBaseAppRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> customerIds = records.stream().map(CrmCustomerBaseAppRespVo::getCustomerId).toList();
        crmCustomerCacheService.cacheCustomerByCustomerIds(customerIds);
    }

    *//**
     * 缓存数据处理
     *
     * @param customerIds 客户id
     *//*
    public void handlerCustomerCacheByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        crmCustomerCacheService.cacheCustomerByCustomerIds(customerIds);
    }*/

}