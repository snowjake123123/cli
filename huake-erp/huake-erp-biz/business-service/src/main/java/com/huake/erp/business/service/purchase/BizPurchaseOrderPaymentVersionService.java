package com.huake.erp.business.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderPaymentVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderPaymentVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderBaseAddVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 历史版本-采购订单相关付款计划信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderPaymentVersionService extends ServiceImpl<BizPurchaseOrderPaymentVersionMapper, BizPurchaseOrderPaymentVersion> {

    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizPurchaseOrderPaymentVersion>()
                .eq(BizPurchaseOrderPaymentVersion::getVersionId, versionId));
    }

    /**
     * 添加采购订单付款计划信息
     *
     * @param addVo 添加入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> add(BizPurchaseOrderBaseAddVo addVo) {
        bizPurchaseOrderBaseVersionCheckService.checkVersion(addVo.getVersionId());
        BizPurchaseOrderPaymentVersion bizPurchaseOrderPaymentVersion = new BizPurchaseOrderPaymentVersion();
        BeanUtil.copyProperties(addVo, bizPurchaseOrderPaymentVersion);
        save(bizPurchaseOrderPaymentVersion);
        return BaseResult.ofSuccess(bizPurchaseOrderPaymentVersion.getId());
    }

    /**
     * 删除采购订单付款计划信息
     *
     * @param ids 删除参数对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> delete(List<Long> ids) {
        removeByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改采购订单付款计划信息
     *
     * @param partialVo 修改参数对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkPaymentVersion(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderPaymentVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderPaymentVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
