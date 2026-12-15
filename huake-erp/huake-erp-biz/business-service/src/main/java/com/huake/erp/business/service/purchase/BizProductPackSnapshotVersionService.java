package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizProductPackSnapshotVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderBaseVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import com.huake.erp.business.service.sale.BizDomesticOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizDomesticOrderProductVersionService;
import com.huake.erp.business.service.sale.BizExportOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizExportOrderProductVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeVersionCheckService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 历史版本-订单产品包装快照 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizProductPackSnapshotVersionService extends ServiceImpl<BizProductPackSnapshotVersionMapper, BizProductPackSnapshotVersion> {

    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private BizPurchaseOrderBaseVersionService bizPurchaseOrderBaseVersionService;
    @Resource
    private BizExportOrderBaseVersionService bizExportOrderBaseVersionService;
    @Resource
    private BizDomesticOrderBaseVersionService bizDomesticOrderBaseVersionService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;
    @Resource
    private BizDomesticOrderProductVersionService bizDomesticOrderProductVersionService;
    @Resource
    private BizExportOrderProductVersionService bizExportOrderProductVersionService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
    }

    /**
     * 添加历史版本-订单产品包装快照
     *
     * @param purchaseOrderProductVersion 订单产品快照
     * @param pdPackageId                 产品包装id
     */
    public Long addPurchasePackSnapshotVersion(BizPurchaseOrderProductVersion purchaseOrderProductVersion, Long pdPackageId) {
        PdPackage pdPackage = pdPackageService.getById(pdPackageId);
        BizPurchaseOrderBaseVersion bizPurchaseOrderBaseVersion = bizPurchaseOrderBaseVersionService.getById(purchaseOrderProductVersion.getVersionId());
        if (Objects.isNull(pdPackage)) {
            throw new ServiceException(ProductErrorCode.E59312);
        }

        BizProductPackSnapshotVersion pdPackageSnapshot = new BizProductPackSnapshotVersion();
        BeanUtils.copyProperties(pdPackage, pdPackageSnapshot);
        pdPackageSnapshot.setOrgId(bizPurchaseOrderBaseVersion.getOrgId());
        pdPackageSnapshot.setOrderId(bizPurchaseOrderBaseVersion.getOrderId());
        pdPackageSnapshot.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        pdPackageSnapshot.setPdPackageId(pdPackageId);
        pdPackageSnapshot.setVersionId(purchaseOrderProductVersion.getVersionId());
        pdPackageSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        save(pdPackageSnapshot);
        return pdPackageSnapshot.getPdPackageSnapshotId();
    }

    /**
     * 添加历史版本-订单产品包装快照
     *
     * @param bizExportOrderProductVersion 出口订单产品信息
     * @param pdPackageId                  产品包装id
     * @return 包装Id
     */
    public Long addExportOrderPackSnapshotVersion(BizExportOrderProductVersion bizExportOrderProductVersion, Long pdPackageId) {
        PdPackage pdPackage = pdPackageService.getById(pdPackageId);
        if (Objects.isNull(pdPackage)) {
            throw new ServiceException(ProductErrorCode.E59312);
        }
        BizExportOrderBaseVersion bizExportOrderBaseVersion = bizExportOrderBaseVersionService.getById(bizExportOrderProductVersion.getVersionId());

        BizProductPackSnapshotVersion pdPackageSnapshot = new BizProductPackSnapshotVersion();
        BeanUtils.copyProperties(pdPackage, pdPackageSnapshot);
        pdPackageSnapshot.setOrgId(bizExportOrderBaseVersion.getOrgId());
        pdPackageSnapshot.setOrderId(bizExportOrderBaseVersion.getId());
        pdPackageSnapshot.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        pdPackageSnapshot.setPdPackageId(pdPackageId);
        pdPackageSnapshot.setVersionId(bizExportOrderProductVersion.getVersionId());
        pdPackageSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        save(pdPackageSnapshot);
        return pdPackageSnapshot.getPdPackageSnapshotId();
    }

    /**
     * 内销订单增加包装信息
     *
     * @param bizDomesticOrderProductVersion 内销订单产品信息
     * @param pdPackageId                    产品包装id
     * @return 包装Id
     */
    public Long addDomesticOrderPackSnapshotVersion(BizDomesticOrderProductVersion bizDomesticOrderProductVersion, Long pdPackageId) {
        PdPackage pdPackage = pdPackageService.getById(pdPackageId);
        if (Objects.isNull(pdPackage)) {
            throw new ServiceException(ProductErrorCode.E59312);
        }
        BizDomesticOrderBaseVersion bizDomesticOrderBaseVersion = bizDomesticOrderBaseVersionService.getById(bizDomesticOrderProductVersion.getVersionId());
        BizProductPackSnapshotVersion pdPackageSnapshot = new BizProductPackSnapshotVersion();
        BeanUtils.copyProperties(pdPackage, pdPackageSnapshot);
        pdPackageSnapshot.setOrgId(bizDomesticOrderBaseVersion.getOrgId());
        pdPackageSnapshot.setOrderId(bizDomesticOrderBaseVersion.getOrderId());
        pdPackageSnapshot.setOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        pdPackageSnapshot.setPdPackageId(pdPackageId);
        pdPackageSnapshot.setVersionId(bizDomesticOrderBaseVersion.getVersionId());
        pdPackageSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        save(pdPackageSnapshot);
        return pdPackageSnapshot.getPdPackageSnapshotId();
    }

    /**
     * 修改历史版本-内销订单产品包装快照
     *
     * @param partialVo 修改参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> editDomesticPackData(EditPartialVo partialVo) {
        BizDomesticOrderProductVersion bizDomesticOrderProductVersion = bizDomesticOrderProductVersionService.getById(partialVo.getId());
        bizSaleOrderChangeVersionCheckService.checkDomesticOrderProduct(bizDomesticOrderProductVersion);
        // 获取包装快照信息
        return editPackCommonData(bizDomesticOrderProductVersion.getVersionId(), bizDomesticOrderProductVersion.getPackageSnapshotId(), partialVo);
    }

    /**
     * 修改历史版本-出口订单产品包装快照
     *
     * @param partialVo 修改参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> editExportPackData(EditPartialVo partialVo) {
        BizExportOrderProductVersion bizExportOrderProductVersion = bizExportOrderProductVersionService.getById(partialVo.getId());
        bizSaleOrderChangeVersionCheckService.checkExportOrderProduct(bizExportOrderProductVersion);
        // 获取包装快照信息
        return editPackCommonData(bizExportOrderProductVersion.getVersionId(), bizExportOrderProductVersion.getPackageSnapshotId(), partialVo);
    }

    /**
     * 根据销售订单删除包装快照
     *
     * @param packageSnapshotId 包装快照Id
     * @param versionId         历史版本Id
     */
    public void removeIdByVersionId(Long packageSnapshotId, Long versionId) {
        BizProductPackSnapshotVersion productPackSnapshotVersion = getProductPackSnapshotVersion(packageSnapshotId, versionId);
        if (Objects.nonNull(productPackSnapshotVersion)) {
            removeById(productPackSnapshotVersion.getId());
        }
    }

    /**
     * 修改历史版本-包装快照信息
     *
     * @param versionId         历史版本Id
     * @param packageSnapshotId 历史版本Id
     * @param partialVo         修改参数
     * @return 结果
     */
    private BaseResult<Void> editPackCommonData(Long versionId, Long packageSnapshotId, EditPartialVo partialVo) {
        BizProductPackSnapshotVersion bizProductPackSnapshotVersion = getProductPackSnapshotVersion(versionId, packageSnapshotId);
        if (Objects.isNull(bizProductPackSnapshotVersion)) {
            throw new ServiceException(ProductErrorCode.E59312);
        }
        UpdateWrapper<BizProductPackSnapshotVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizProductPackSnapshotVersion.class, bizProductPackSnapshotVersion.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据历史版本Id获取包装快照信息
     *
     * @param versionId           历史版本Id
     * @param pdPackageSnapshotId 包装快照Id
     * @return 包装快照信息
     */
    private BizProductPackSnapshotVersion getProductPackSnapshotVersion(Long versionId, Long pdPackageSnapshotId) {
        LambdaQueryWrapper<BizProductPackSnapshotVersion> queryWrapper = new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                .eq(BizProductPackSnapshotVersion::getVersionId, versionId)
                .eq(BizProductPackSnapshotVersion::getPdPackageSnapshotId, pdPackageSnapshotId);
        return getOne(queryWrapper);
    }
}
