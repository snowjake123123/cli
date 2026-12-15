package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderChangeMapper;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderFinanceVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderLogisticsVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderPaymentVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderTradeVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserAuthScopeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Set;

/**
 * 数据校验服务类
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Service
public class BizPurchaseOrderBaseVersionCheckService extends ServiceImpl<BizPurchaseOrderChangeMapper, BizPurchaseOrderChange> {

    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;

    /**
     * 校验变更单是否存在
     *
     * @param versionId 变更单id
     */
    public void checkVersion(Long versionId) {
        BizPurchaseOrderChange bizPurchaseOrderBaseVersion = getById(versionId);
        if (bizPurchaseOrderBaseVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 校验单据状态
        if (!Objects.equals(bizPurchaseOrderBaseVersion.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Set<Long> scopeAsDirectionLeaderWithSub = sysUserAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        scopeAsDirectionLeaderWithSub.add(user.getUserId());

        // 检验人员权限问题
        if (!scopeAsDirectionLeaderWithSub.contains(bizPurchaseOrderBaseVersion.getPreparedBy()) && !scopeAsDirectionLeaderWithSub.contains(bizPurchaseOrderBaseVersion.getSourcePreparedBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_CANCEL);
        }
    }

    /**
     * 校验变更单费用是否存在
     *
     * @param bizCostVersion 采购变更单id
     */
    public void checkCostVersion(BizCostVersion bizCostVersion) {
        if (bizCostVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizCostVersion.getVersionId());
    }

    /**
     * 校验变更单财务信息是否存在
     *
     * @param bizPurchaseOrderFinanceVersion 采购变更单财务信息
     */
    public void checkFinanceVersion(BizPurchaseOrderFinanceVersion bizPurchaseOrderFinanceVersion) {
        if (bizPurchaseOrderFinanceVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizPurchaseOrderFinanceVersion.getVersionId());
    }

    /**
     * 校验变更单物流信息是否存在
     *
     * @param bizPurchaseOrderLogisticsVersion 采购变更单物流信息
     */
    public void checkLogisticsVersion(BizPurchaseOrderLogisticsVersion bizPurchaseOrderLogisticsVersion) {
        if (bizPurchaseOrderLogisticsVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizPurchaseOrderLogisticsVersion.getVersionId());
    }

    /**
     * 校验变更单付款信息是否存在
     *
     * @param bizPurchaseOrderPaymentVersion 采购变更单付款信息
     */
    public void checkPaymentVersion(BizPurchaseOrderPaymentVersion bizPurchaseOrderPaymentVersion) {
        if (bizPurchaseOrderPaymentVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizPurchaseOrderPaymentVersion.getVersionId());
    }

    /**
     * 校验变更单产品信息是否存在
     *
     * @param bizPurchaseOrderProductVersion 采购变更单产品信息
     */
    public void checkProductVersion(BizPurchaseOrderProductVersion bizPurchaseOrderProductVersion) {
        if (bizPurchaseOrderProductVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizPurchaseOrderProductVersion.getVersionId());
    }

    /**
     * 校验变更单交易信息是否存在
     *
     * @param bizPurchaseOrderTradeVersion 采购变更单交易信息
     */
    public void checkTradeVersion(BizPurchaseOrderTradeVersion bizPurchaseOrderTradeVersion) {
        if (bizPurchaseOrderTradeVersion == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkVersion(bizPurchaseOrderTradeVersion.getVersionId());
    }

    /**
     * 校验变更单是否存在
     *
     * @param bizPurchaseOrderChange 采购变更单
     */
    public void checkPurchaseOrderChange(BizPurchaseOrderChange bizPurchaseOrderChange) {
        if (bizPurchaseOrderChange == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
    }
}
