package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizDomesticOrderTradeVersionMapper;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderTradeVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-内销订单贸易信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizDomesticOrderTradeVersionService extends ServiceImpl<BizDomesticOrderTradeVersionMapper, BizDomesticOrderTradeVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    /**
     * 内销订单贸易信息数据调整
     *
     * @param partialVo 触发式保存交易信息更新
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialTrade(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkDomesticOrdeTrade(getById(partialVo.getId()));
        UpdateWrapper<BizDomesticOrderTradeVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizDomesticOrderTradeVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
