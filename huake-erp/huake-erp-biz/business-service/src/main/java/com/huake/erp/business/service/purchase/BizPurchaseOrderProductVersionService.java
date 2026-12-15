package com.huake.erp.business.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderProductVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizProductSkuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderBaseVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizProductPackEditVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderBaseAddVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 历史版本-采购订单相关产品信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderProductVersionService extends ServiceImpl<BizPurchaseOrderProductVersionMapper, BizPurchaseOrderProductVersion> {

    @Resource
    private BizPurchaseOrderBaseVersionService bizPurchaseOrderBaseVersionService;
    @Resource
    private BizProductSpuSnapshotVersionService bizProductSpuSnapshotVersionService;
    @Resource
    private BizProductSkuSnapshotVersionService bizProductSkuSnapshotVersionService;
    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;
    @Resource
    private BizProductPackSnapshotVersionService bizProductPackSnapshotVersionService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizPurchaseOrderProductVersion>()
                .eq(BizPurchaseOrderProductVersion::getVersionId, versionId));
    }

    /**
     * 新增订单相关产品信息
     *
     * @param addVo 采购变更单产品信息
     * @return 返回信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> add(BizPurchaseOrderBaseAddVo addVo) {
        bizPurchaseOrderBaseVersionCheckService.checkVersion(addVo.getVersionId());
        BizPurchaseOrderProductVersion bizPurchaseOrderProductVersion = new BizPurchaseOrderProductVersion();
        BeanUtils.copyProperties(addVo, bizPurchaseOrderProductVersion);
        bizPurchaseOrderProductVersion.setSpuSnapshotId(NumberConstants.LONG_ZERO);
        bizPurchaseOrderProductVersion.setSkuSnapshotId(NumberConstants.LONG_ZERO);
        save(bizPurchaseOrderProductVersion);
        return BaseResult.ofSuccess(bizPurchaseOrderProductVersion.getId());
    }

    /**
     * 删除产品信息
     *
     * @param ids 参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> delete(List<Long> ids) {
        removeByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改产品信息(除产品档案信息)
     *
     * @param partialVo 更新产品信息
     * @return 返回数据
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkProductVersion(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderProductVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderProductVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改产品信息(产品档案信息)
     *
     * @param productVersion 更新产品信息
     * @return 返回数据
     */
    @Transactional
    public BaseResult<Long> editInfo(BizPurchaseOrderProductVersion productVersion) {
        BizPurchaseOrderProductVersion purchaseOrderProductVersion = getById(productVersion.getId());
        bizPurchaseOrderBaseVersionCheckService.checkProductVersion(purchaseOrderProductVersion);
        Long productId = productVersion.getId();
        // 删除快照产品信息
        bizProductSpuSnapshotVersionService.removeById(purchaseOrderProductVersion.getSpuSnapshotId());
        bizProductSkuSnapshotVersionService.removeById(purchaseOrderProductVersion.getSkuSnapshotId());

        BizPurchaseOrderBaseVersion orderBaseVersion = bizPurchaseOrderBaseVersionService.getById(purchaseOrderProductVersion.getVersionId());
        // 新增产品快照信息
        BizProductSpuSnapshotVersion bizProductSpuSnapshotVersion = new BizProductSpuSnapshotVersion();
        BeanUtil.copyProperties(productVersion, bizProductSpuSnapshotVersion);
        bizProductSpuSnapshotVersion.setId(IdWorker.getId());
        bizProductSpuSnapshotVersion.setSpuSnapshotId(bizProductSpuSnapshotVersion.getId());
        bizProductSpuSnapshotVersion.setVersionId(purchaseOrderProductVersion.getVersionId());
        bizProductSpuSnapshotVersion.setSnapshotOrderId(orderBaseVersion.getOrderId());
        bizProductSpuSnapshotVersion.setSnapshotOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        bizProductSpuSnapshotVersionService.save(bizProductSpuSnapshotVersion);

        BizProductSkuSnapshotVersion bizProductSkuSnapshotVersion = new BizProductSkuSnapshotVersion();
        BeanUtil.copyProperties(productVersion, bizProductSkuSnapshotVersion);
        bizProductSkuSnapshotVersion.setId(IdWorker.getId());
        bizProductSkuSnapshotVersion.setSkuSnapshotId(bizProductSkuSnapshotVersion.getId());
        bizProductSkuSnapshotVersion.setSpuSnapshotId(bizProductSpuSnapshotVersion.getSpuSnapshotId());
        bizProductSkuSnapshotVersion.setVersionId(purchaseOrderProductVersion.getVersionId());
        bizProductSkuSnapshotVersionService.save(bizProductSkuSnapshotVersion);
        // 新增产品信息
        productVersion.setSpuSnapshotId(bizProductSpuSnapshotVersion.getId());
        productVersion.setSkuSnapshotId(bizProductSkuSnapshotVersion.getId());
        productVersion.setVersionId(purchaseOrderProductVersion.getVersionId());
        updateById(productVersion);
        return BaseResult.ofSuccess(productId);
    }

    public BaseResult<Long> editPack(BizProductPackEditVo productPackEditVo) {
        BizPurchaseOrderProductVersion purchaseOrderProductVersion = getById(productPackEditVo.getId());
        bizPurchaseOrderBaseVersionCheckService.checkProductVersion(purchaseOrderProductVersion);

        // 判断存在历史中存在快照信息则删除
        if (Objects.nonNull(purchaseOrderProductVersion.getPackageSnapshotId())) {
            bizProductPackSnapshotVersionService.removeById(purchaseOrderProductVersion.getPackageSnapshotId());
        }
        Long pdPackageId = productPackEditVo.getPdPackageId();
        // 表示删除包装方式
        if (Objects.isNull(pdPackageId)) {
            // 更新产品快照信息
            updatePackIdById(productPackEditVo.getId(), null);
            return BaseResult.ofSuccess();
        }
        // 删除 原快照信息
        if (Objects.nonNull(purchaseOrderProductVersion.getPackageSnapshotId())) {
            bizProductPackSnapshotVersionService.removeById(purchaseOrderProductVersion.getPackageSnapshotId());
        }

        // 新增快照信息
        Long pdPackageSnapshotId = bizProductPackSnapshotVersionService.addPurchasePackSnapshotVersion(purchaseOrderProductVersion, pdPackageId);
        // 更新产品的包装快照信息
        updatePackIdById(productPackEditVo.getId(), pdPackageSnapshotId);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据主键设置包装方式
     *
     * @param id                  产品id
     * @param pdPackageSnapshotId 包装快照id
     */
    private void updatePackIdById(Long id, Long pdPackageSnapshotId) {
        LambdaUpdateWrapper<BizPurchaseOrderProductVersion> updateWrapper = new LambdaUpdateWrapper<BizPurchaseOrderProductVersion>()
                .set(BizPurchaseOrderProductVersion::getPackageSnapshotId, pdPackageSnapshotId)
                .eq(BizPurchaseOrderProductVersion::getId, id);
        update(updateWrapper);
    }
}
