package com.huake.erp.business.service.sale;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizOrderDefinitionVersionMapper;
import com.huake.erp.business.entity.sale.version.BizOrderDefinitionVersion;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 历史版本-出口订单自定义字段信息 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizOrderDefinitionVersionService extends ServiceImpl<BizOrderDefinitionVersionMapper, BizOrderDefinitionVersion> {

    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    /**
     * 出口订单自定义字段信息局部保存
     *
     * @param partialVo 更新数据
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialDefinition(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkExportOrderDefinitionVersion(getById(partialVo.getId()));
        UpdateWrapper<BizOrderDefinitionVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizOrderDefinitionVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
