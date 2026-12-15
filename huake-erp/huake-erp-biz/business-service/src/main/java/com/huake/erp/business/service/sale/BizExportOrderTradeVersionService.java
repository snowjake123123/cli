package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizExportOrderTradeVersionMapper;
import com.huake.erp.business.entity.sale.version.BizExportOrderTradeVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-出口订单贸易信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizExportOrderTradeVersionService extends ServiceImpl<BizExportOrderTradeVersionMapper, BizExportOrderTradeVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    /**
     * 出口订单贸易信息数据调整
     *
     * @param partialVo 触发式保存交易信息更新
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialTrade(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkExportOrdeTrade(getById(partialVo.getId()));
        UpdateWrapper<BizExportOrderTradeVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizExportOrderTradeVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
