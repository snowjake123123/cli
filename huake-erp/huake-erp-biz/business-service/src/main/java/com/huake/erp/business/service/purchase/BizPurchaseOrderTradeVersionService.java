package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderTradeVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderTradeVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-采购订单相关交易信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderTradeVersionService extends ServiceImpl<BizPurchaseOrderTradeVersionMapper, BizPurchaseOrderTradeVersion> {

    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizPurchaseOrderTradeVersion>()
                .eq(BizPurchaseOrderTradeVersion::getVersionId, versionId));
    }

    /**
     * 修改采购订单交易信息
     *
     * @param partialVo 修改参数
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkTradeVersion(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderTradeVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderTradeVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
