package com.huake.erp.business.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizCostVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.service.sale.BizSaleOrderChangeVersionCheckService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderBaseAddVo;
import com.huake.erp.business.vo.req.sale.BizPartialCommonDelReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderBaseAddVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 历史版本-费用信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizCostVersionService extends ServiceImpl<BizCostVersionMapper, BizCostVersion> {

    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    public void deleteByVersionId(Long versionId) {
        getBaseMapper().physicalDeleteByVersionId(versionId);
    }

    /**
     * 删除采购订单
     *
     * @param ids 删除入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> delete(List<Long> ids) {
        // 删除当前单据
        removeByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改采购订单
     *
     * @param partialVo 修改入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkCostVersion(getById(partialVo.getId()));
        return basePartialCost(partialVo);
    }

    /**
     * 保存采购订单
     *
     * @param addVo 保存入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addPurChaseOrder(BizPurchaseOrderBaseAddVo addVo) {
        bizPurchaseOrderBaseVersionCheckService.checkVersion(addVo.getVersionId());
        BizCostVersion bizCostVersion = new BizCostVersion();
        BeanUtil.copyProperties(addVo, bizCostVersion);
        bizCostVersion.setBillId(addVo.getPurchaseId());
        bizCostVersion.setBillType(BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER.getValue());
        save(bizCostVersion);
        return BaseResult.ofSuccess(bizCostVersion.getId());
    }

    /**
     * 添加出口订单费用信息
     *
     * @param bizSaleOrderBaseAddVo 添加入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addExportCost(BizSaleOrderBaseAddVo bizSaleOrderBaseAddVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(bizSaleOrderBaseAddVo.getVersionId());
        BizCostVersion bizCostVersion = new BizCostVersion();
        BeanUtil.copyProperties(bizSaleOrderBaseAddVo, bizCostVersion);
        bizCostVersion.setId(null);
        bizCostVersion.setBillId(bizSaleOrderBaseAddVo.getId());
        bizCostVersion.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        save(bizCostVersion);
        return BaseResult.ofSuccess(bizCostVersion.getId());
    }

    /**
     * 添加出口订单费用信息
     *
     * @param bizSaleOrderBaseAddVo 添加入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addDomesticCost(BizSaleOrderBaseAddVo bizSaleOrderBaseAddVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(bizSaleOrderBaseAddVo.getVersionId());
        BizCostVersion bizCostVersion = new BizCostVersion();
        BeanUtil.copyProperties(bizSaleOrderBaseAddVo, bizCostVersion);
        bizCostVersion.setId(null);
        bizCostVersion.setBillId(bizSaleOrderBaseAddVo.getId());
        bizCostVersion.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        save(bizCostVersion);
        return BaseResult.ofSuccess(bizCostVersion.getId());
    }

    /**
     * 修改出口订单费用信息
     *
     * @param partialVo 添加入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialCost(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkExportOrderCost(getById(partialVo.getId()));
        return basePartialCost(partialVo);
    }

    /**
     * 删除出口订单费用信息
     *
     * @param reqVo 删除入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> deleteExportOrderCost(BizPartialCommonDelReqVo reqVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(reqVo.getId());
        // 删除当前单据
        removeByIds(reqVo.getRemoveIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 修改出口订单费用信息
     *
     * @param partialVo 修改入参对象
     * @return 是否成功
     */
    private BaseResult<Void> basePartialCost(EditPartialVo partialVo) {
        UpdateWrapper<BizCostVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizCostVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
