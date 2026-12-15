package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.util.BooleanUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 客户详情类是否可以查看服务类
 *
 * @author heyangyang
 * @since 2023-09-26
 */
@Service
@Slf4j
public class CrmCustomerDetailAuthorityService {
    @Resource
    private CrmCustomerBaseMapper crmCustomerBaseMapper;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmChargeUserService crmChargeUserService;

    /**
     * 权限校验
     *
     * @param crmCustomerBase 客户信息
     */
    public ErrorCodeModel checkAuthority(CrmCustomerBase crmCustomerBase) {
        if (Objects.isNull(crmCustomerBase) || Objects.equals(crmCustomerBase.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            return CustomerErrorCode.CUSTOMER_NOT_EXIST;
        }
        // 判断是否被删除到回收站 判断是否有回收站权限
        List<CurrUserMenuRespVo> menuList = SecurityUtil.getUser().getMenuList();
        if (Objects.equals(RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType(), crmCustomerBase.getRecycleType())
                || Objects.equals(RecycleTypeEnum.RECYCLE.getType(), crmCustomerBase.getRecycleType())) {
            if (menuList.stream().noneMatch(menu -> Objects.equals(menu.getPermission(), PermissionPrefixConstants.CRM_RECYCLE_PERMISSION))) {
                return PopErrorCode.CRM_DETAIL_NOT_AUTHORITY;
            }
            log.info("客户在回收站列表中：{}", crmCustomerBase.getCustomerId());
            return null;
        }

        // 判断是否存在客户池权限
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_CUSTOMER_POOL_LIST))
                && Objects.equals(crmCustomerBase.getCustomerStatus(), CustomerStatusEnum.CUSTOMER_POOL.getValue())) {
            log.info("客户在客户池列表中：{}", crmCustomerBase.getCustomerId());
            return null;
        }

        // 判断是否存在黑名单权限
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_BLACKLIST_LIST))
                && Objects.equals(crmCustomerBase.getCustomerStatus(), CustomerStatusEnum.BLACK_LIST.getValue())) {
            log.info("客户在黑名单列表中：{}", crmCustomerBase.getCustomerId());
            return null;
        }

        // 判断是否存在公海池权限 (需要区分是否可以查看全部公海的权限)
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_OPEN_POOL_LIST))
                && Objects.equals(crmCustomerBase.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue())
                && customerOpenPoll(crmCustomerBase.getCustomerId())) {
            log.info("客户在公海池列表中：{}", crmCustomerBase.getCustomerId());
            return null;
        }
        boolean dynamic = Objects.equals(crmCustomerBase.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())
                && dynamicPermission(crmCustomerBase, menuList);
        // 动态权限客户
        return dynamic ? null : PopErrorCode.CRM_DETAIL_NOT_AUTHORITY;
    }

    /**
     * 判断是否是公海池中的客户
     *
     * @param customerId 客户id
     * @return 是否存在客户
     */
    private boolean customerOpenPoll(Long customerId) {
        // 判断公海权限
        List<Long> deptList = crmOpenPoolService.getAllDeptIds();
        if (CollUtil.isEmpty(deptList)) {
            return true;
        }

        CrmOpenPoolQueryReqVo crmOpenPoolReqVo = new CrmOpenPoolQueryReqVo();
        crmOpenPoolReqVo.setCustomerIds(Collections.singletonList(customerId));
        crmOpenPoolReqVo.setDeptIds(deptList);
        int count = crmOpenPoolService.getBaseMapper().selectAuthorityCustomerCount(crmOpenPoolReqVo);
        return count > 0;
    }

    /**
     * 动态权限客户
     *
     * @param customerBase 客户信息
     * @param menuList     所拥有菜单信息
     * @return 是否存在客户
     */
    public boolean dynamicPermission(CrmCustomerBase customerBase, List<CurrUserMenuRespVo> menuList) {
        CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel = new CrmCustomerBaseDynamicDataPageSelVo();
        crmCustomerBasePageSel.setCustomerIds(Collections.singletonList(customerBase.getCustomerId()));
        crmCustomerBasePageSel.setOrgId(SecurityUtil.getCurrentOrgId());
        if (crmCustomerBaseMapper.selectAuthorityCustomerCount(crmCustomerBasePageSel) == 0) {
            return false;
        }

        // 私海全部客户权限标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_PRIVATE_ALL))) {
            return true;
        }

        // 私海客户待跟进权限标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_PRIVATE_FOLLOW))) {
            List<CrmChargeUser> crmChargeUserList = crmChargeUserService.asyncCrmChargeUserByCustomIds(Collections.singletonList(customerBase.getCustomerId()));
            if (crmChargeUserList.stream().anyMatch(crmChargeUser -> BooleanUtils.isTrue(crmChargeUser.getFollowedUp()))) {
                return true;
            }
        }

        // 私海客户未成交权限标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_PRIVATE_UNSETTLED))) {
            if (StringUtils.equals(customerBase.getDealStatus(), CustomerDealStatusEnum.UNSETTLED.getDealStatus())) {
                return true;
            }
        }

        // 私海客户成交权限标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_PRIVATE_DEAL))) {
            if (StringUtils.equals(customerBase.getDealStatus(), CustomerDealStatusEnum.CLOSED.getDealStatus())) {
                return true;
            }
        }

        // 私海客户重点权限标识
        if (menuList.stream().anyMatch(menu -> StringUtils.equals(menu.getPermission(), PermissionPrefixConstants.CRM_PRIVATE_IMPORTANCE))) {
            if (StringUtils.equals(customerBase.getTraceStatusName(), CustomerDealStatusEnum.CLOSED.getDealStatus())) {
                return true;
            }
        }
        return false;
    }

}
