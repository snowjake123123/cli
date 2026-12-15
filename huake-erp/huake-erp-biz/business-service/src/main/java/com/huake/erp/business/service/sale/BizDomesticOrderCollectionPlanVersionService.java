package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizDomesticOrderCollectionPlanVersionMapper;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderCollectionPlanVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.sale.BizPartialCommonDelReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderBaseAddVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-内销订单收款计划信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizDomesticOrderCollectionPlanVersionService extends ServiceImpl<BizDomesticOrderCollectionPlanVersionMapper, BizDomesticOrderCollectionPlanVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    /**
     * 新增收款计划信息
     *
     * @param bizSaleOrderBaseAddVo 触发式保存收款计划信息新增
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addDomesticOrderCollectionPlan(BizSaleOrderBaseAddVo bizSaleOrderBaseAddVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(bizSaleOrderBaseAddVo.getVersionId());
        BizDomesticOrderCollectionPlanVersion bizDomesticOrderCollectionPlanVersion = new BizDomesticOrderCollectionPlanVersion();
        bizDomesticOrderCollectionPlanVersion.setVersionId(bizSaleOrderBaseAddVo.getVersionId());
        bizDomesticOrderCollectionPlanVersion.setOrderId(bizSaleOrderBaseAddVo.getId());
        save(bizDomesticOrderCollectionPlanVersion);
        return BaseResult.ofSuccess(bizDomesticOrderCollectionPlanVersion.getPlanId());
    }

    /**
     * 触发式保存收款计划信息更新
     *
     * @param partialVo 触发式保存收款计划信息更新
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialCollectionPlan(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkDomesticOrderCollectionPlay(getById(partialVo.getId()));
        UpdateWrapper<BizDomesticOrderCollectionPlanVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizDomesticOrderCollectionPlanVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除收款计划信息
     *
     * @param reqVo 删除收款计划信息
     * @return BaseResult 删除收款计划信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> deleteDomesticOrderCollectionPlan(BizPartialCommonDelReqVo reqVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(reqVo.getId());
        removeBatchByIds(reqVo.getRemoveIds());
        return BaseResult.ofSuccess();
    }
}
