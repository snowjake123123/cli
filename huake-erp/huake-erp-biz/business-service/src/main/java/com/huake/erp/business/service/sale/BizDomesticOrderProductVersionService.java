package com.huake.erp.business.service.sale;

import java.util.Set;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.common.tools.exception.ServiceException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizDomesticOrderProductVersionMapper;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.service.purchase.BizProductPackSnapshotVersionService;
import com.huake.erp.business.service.purchase.BizProductSpuSnapshotVersionService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizProductPackEditVo;
import com.huake.erp.business.vo.req.sale.BizPartialCommonDelReqVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 历史版本-内销订单产品信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizDomesticOrderProductVersionService extends ServiceImpl<BizDomesticOrderProductVersionMapper, BizDomesticOrderProductVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;
    @Lazy
    @Resource
    private BizSaleOrderChangeService saleChangeService;
    @Resource
    private BizProductPackSnapshotVersionService bizProductPackSnapshotVersionService;
    @Resource
    private BizProductSpuSnapshotVersionService bizProductSpuSnapshotVersionService;

    /**
     * 内销订单产品数据调整
     *
     * @param partialVo 数据
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialProduct(EditPartialVo partialVo) {
        BizDomesticOrderProductVersion current = getById(partialVo.getId());
        bizSaleOrderChangeVersionCheckService.checkDomesticOrderProduct(current);
        // 局部编辑也需核对原产品行、变更版本和产品ID，不能绕过完整版本的数量校验。
        Set<String> allowed = Set.of("unitPrice", "quantity", "count", "giveawayCount", "overShortRatio", "overshortRatio",
                "remark", "orderAmount", "valueAddedTax", "baseCurrencyTaxAmount", "baseCurrencyProductAmount", "baseCurrencyOrderAmount");
        if (!allowed.containsAll(partialVo.getFieldMap().keySet())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, partialVo.getId(), "不允许局部修改版本或产品身份");
        }
        UpdateWrapper<BizDomesticOrderProductVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizDomesticOrderProductVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        saleChangeService.validateQuantityVersion(current.getVersionId());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除内销订单产品
     *
     * @param reqVo 数据
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> deleteDomesticOrderProduct(BizPartialCommonDelReqVo reqVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(reqVo.getId());
        if (reqVo.getRemoveIds() == null || reqVo.getRemoveIds().isEmpty()) {
            return BaseResult.ofSuccess();
        }
        List<BizDomesticOrderProductVersion> removeProductList = list(new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                .eq(BizDomesticOrderProductVersion::getVersionId, reqVo.getId()).in(BizDomesticOrderProductVersion::getId, reqVo.getRemoveIds()));
        if (removeProductList.size() != reqVo.getRemoveIds().stream().distinct().count()) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, reqVo.getId(), "删除行不属于当前版本");
        }
        if (CollUtil.isEmpty(removeProductList)) {
            return BaseResult.ofSuccess();
        }
        // 版本快照可能被同版本其他行引用，删除产品时保留，随删除整个变更版本统一删除。
        // 删除当前单据
        removeByIds(removeProductList.stream().map(BizDomesticOrderProductVersion::getId).toList());
        saleChangeService.validateQuantityVersion(reqVo.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 修改产品包装
     *
     * @param productPackEditVo 数据
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> editPack(BizProductPackEditVo productPackEditVo) {
        BizDomesticOrderProductVersion bizDomesticOrderProductVersion = getById(productPackEditVo.getId());
        bizSaleOrderChangeVersionCheckService.checkDomesticOrderProduct(bizDomesticOrderProductVersion);
        Long pdPackageId = productPackEditVo.getPdPackageId();
        // 表示删除包装方式
        if (Objects.isNull(pdPackageId)) {
            // 更新产品快照信息
            updatePackIdById(productPackEditVo.getId(), null);
            return BaseResult.ofSuccess();
        }
        // 删除旧的快照信息
        if (Objects.nonNull(bizDomesticOrderProductVersion.getPackageSnapshotId())) {
            bizProductPackSnapshotVersionService.removeIdByVersionId(bizDomesticOrderProductVersion.getPackageSnapshotId(), bizDomesticOrderProductVersion.getVersionId());
        }
        // 新增快照信息
        Long pdPackageSnapshotId = bizProductPackSnapshotVersionService.addDomesticOrderPackSnapshotVersion(bizDomesticOrderProductVersion, pdPackageId);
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
        LambdaUpdateWrapper<BizDomesticOrderProductVersion> updateWrapper = new LambdaUpdateWrapper<BizDomesticOrderProductVersion>()
                .set(BizDomesticOrderProductVersion::getPackageSnapshotId, pdPackageSnapshotId)
                .eq(BizDomesticOrderProductVersion::getId, id);
        update(updateWrapper);
    }

    /**
     * 根据版本id查询内销订单产品信息
     *
     * @param versionId 版本id
     * @return 内销订单产品信息列表
     */
    public List<BizDomesticOrderProductVersion> getOrderProductByVersionId(Long versionId) {
        return baseMapper.getOrderProductByVersionId(versionId);
    }
}
