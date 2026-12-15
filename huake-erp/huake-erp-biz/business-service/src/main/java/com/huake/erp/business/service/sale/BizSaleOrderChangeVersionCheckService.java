package com.huake.erp.business.service.sale;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizSaleOrderChangeMapper;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderCollectionPlanVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderFinancialInfoVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderTradeVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderCollectionPlanVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderFinanceVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderTradeVersion;
import com.huake.erp.business.entity.sale.version.BizOrderDefinitionVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserAuthScopeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.List;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 销售变更单权限校验 服务类
 *
 * @author heyangyang
 * @since 2026-03-16
 */
@Service
@Slf4j
public class BizSaleOrderChangeVersionCheckService extends ServiceImpl<BizSaleOrderChangeMapper, BizSaleOrderChange> {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;

    /**
     * 校验销售变更单权限
     *
     * @param versionId 变更单主键id
     */
    public void checkBizSaleOrderChange(Long versionId) {
        BizSaleOrderChange bizSaleOrderChange = getById(versionId);
        if (Objects.isNull(bizSaleOrderChange)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            saleQuantityGate.holdSales(List.of(bizSaleOrderChange.getSourceOrderId()));
            bizSaleOrderChange = getOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                    .eq(BizSaleOrderChange::getId, versionId)
                    .eq(BizSaleOrderChange::getOrgId, SecurityUtil.getSimpleUser().getOrgId()).last("FOR UPDATE"));
            if (bizSaleOrderChange == null) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
        } else {
            saleQuantityGate.rejectActiveSales(List.of(bizSaleOrderChange.getSourceOrderId()), null);
        }
        // 校验单据状态
        if (!Objects.equals(bizSaleOrderChange.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Set<Long> scopeAsDirectionLeaderWithSub = sysUserAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        scopeAsDirectionLeaderWithSub.add(user.getUserId());

        // 检验人员权限问题
        if (!scopeAsDirectionLeaderWithSub.contains(bizSaleOrderChange.getPreparedBy())
            && !scopeAsDirectionLeaderWithSub.contains(bizSaleOrderChange.getSourcePreparedBy())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_CANCEL);
        }
    }

    /**
     * 出口订单变更单权限校验
     *
     * @param bizExportOrderBaseVersion 出口订单
     */
    public void checkExportOrder(BizExportOrderBaseVersion bizExportOrderBaseVersion) {
        checkVersion(bizExportOrderBaseVersion, BizExportOrderBaseVersion::getVersionId);
    }

    /**
     * 出口订单产品变更单权限校验
     *
     * @param bizExportOrderProductVersion 出口订单产品
     */
    public void checkExportOrderProduct(BizExportOrderProductVersion bizExportOrderProductVersion) {
        checkVersion(bizExportOrderProductVersion, BizExportOrderProductVersion::getVersionId);
    }

    /**
     * 成本变更单权限校验
     *
     * @param bizCostVersion 成本
     */
    public void checkExportOrderCost(BizCostVersion bizCostVersion) {
        checkVersion(bizCostVersion, BizCostVersion::getVersionId);
    }

    /**
     * 出口订单贸易信息变更单权限校验
     *
     * @param bizExportOrderTradeVersion 出口订单贸易信息
     */
    public void checkExportOrdeTrade(BizExportOrderTradeVersion bizExportOrderTradeVersion) {
        checkVersion(bizExportOrderTradeVersion, BizExportOrderTradeVersion::getVersionId);
    }

    /**
     * 出口订单财务信息变更单权限校验
     *
     * @param bizExportOrderFinanceVersion 出口订单财务信息
     */
    public void checkExportOrderFinance(BizExportOrderFinanceVersion bizExportOrderFinanceVersion) {
        checkVersion(bizExportOrderFinanceVersion, BizExportOrderFinanceVersion::getVersionId);
    }

    /**
     * 出口订单收款计划信息变更单权限校验
     *
     * @param bizExportOrderCollectionPlanVersion 出口订单收款计划信息
     */
    public void checkExportOrderCollectionPlay(BizExportOrderCollectionPlanVersion bizExportOrderCollectionPlanVersion) {
        checkVersion(bizExportOrderCollectionPlanVersion, BizExportOrderCollectionPlanVersion::getVersionId);
    }

    /**
     * 订单定义信息变更单权限校验
     *
     * @param bizOrderDefinitionVersion 订单定义信息
     */
    public void checkExportOrderDefinitionVersion(BizOrderDefinitionVersion bizOrderDefinitionVersion) {
        checkVersion(bizOrderDefinitionVersion, BizOrderDefinitionVersion::getVersionId);
    }

    /**
     * 内销订单变更单权限校验
     *
     * @param bizDomesticOrderBaseVersion 内销订单
     */
    public void checkDomesticOrder(BizDomesticOrderBaseVersion bizDomesticOrderBaseVersion) {
        checkVersion(bizDomesticOrderBaseVersion, BizDomesticOrderBaseVersion::getVersionId);
    }

    /**
     * 内销订单产品变更权限校验
     *
     * @param bizDomesticOrderProductVersion 内销产品信息
     */
    public void checkDomesticOrderProduct(BizDomesticOrderProductVersion bizDomesticOrderProductVersion) {
        checkVersion(bizDomesticOrderProductVersion, BizDomesticOrderProductVersion::getVersionId);
    }

    /**
     * 内销订单交易信息校验
     *
     * @param bizDomesticOrderTradeVersion 内销订单交易信息
     */
    public void checkDomesticOrdeTrade(BizDomesticOrderTradeVersion bizDomesticOrderTradeVersion) {
        checkVersion(bizDomesticOrderTradeVersion, BizDomesticOrderTradeVersion::getVersionId);
    }

    /**
     * 内销订单财务信息校验
     *
     * @param bizDomesticOrderFinancialInfoVersion 内销订单财务信息
     */
    public void checkDomesticOrderFinance(BizDomesticOrderFinancialInfoVersion bizDomesticOrderFinancialInfoVersion) {
        checkVersion(bizDomesticOrderFinancialInfoVersion, BizDomesticOrderFinancialInfoVersion::getVersionId);
    }

    /**
     * 内销订单收款信息校验
     *
     * @param bizDomesticOrderCollectionPlanVersion 内销订单收款计划
     */
    public void checkDomesticOrderCollectionPlay(BizDomesticOrderCollectionPlanVersion bizDomesticOrderCollectionPlanVersion) {
        checkVersion(bizDomesticOrderCollectionPlanVersion, BizDomesticOrderCollectionPlanVersion::getVersionId);
    }

    /**
     * 产品包装信息变更单权限校验
     *
     * @param bizProductPackSnapshotVersion 产品包装信息
     */
    public void checkProductPack(BizProductPackSnapshotVersion bizProductPackSnapshotVersion) {
        checkVersion(bizProductPackSnapshotVersion, BizProductPackSnapshotVersion::getVersionId);
    }

    /**
     * 通用版本对象校验方法
     *
     * @param versionObject      版本对象
     * @param versionIdExtractor 提取 versionId 的函数
     * @param <T>                版本对象类型
     */
    private <T> void checkVersion(T versionObject, Function<T, Long> versionIdExtractor) {
        if (Objects.isNull(versionObject)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkBizSaleOrderChange(versionIdExtractor.apply(versionObject));
    }
}
