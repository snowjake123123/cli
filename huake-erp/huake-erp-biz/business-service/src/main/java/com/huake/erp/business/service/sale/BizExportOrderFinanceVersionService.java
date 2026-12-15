package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizExportOrderFinanceVersionMapper;
import com.huake.erp.business.entity.sale.version.BizExportOrderFinanceVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-出口订单财务信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizExportOrderFinanceVersionService extends ServiceImpl<BizExportOrderFinanceVersionMapper, BizExportOrderFinanceVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    /**
     * 出口订单财务信息数据调整
     *
     * @param partialVo 触发式保存财务信息更新
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialFinance(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkExportOrderFinance(getById(partialVo.getId()));
        UpdateWrapper<BizExportOrderFinanceVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizExportOrderFinanceVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
