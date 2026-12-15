package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderFinanceVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderFinanceVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-采购订单相关财务信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderFinanceVersionService extends ServiceImpl<BizPurchaseOrderFinanceVersionMapper, BizPurchaseOrderFinanceVersion> {

    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizPurchaseOrderFinanceVersion>()
                .eq(BizPurchaseOrderFinanceVersion::getVersionId, versionId));
    }

    /**
     * 采购订单基础信息修改
     *
     * @param partialVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkFinanceVersion(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderFinanceVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderFinanceVersion.class, partialVo.getId(), partialVo.getFieldMap());

        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
