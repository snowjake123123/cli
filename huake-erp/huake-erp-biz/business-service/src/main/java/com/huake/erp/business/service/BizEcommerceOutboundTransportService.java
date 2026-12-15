package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOutboundTransportMapper;
import com.huake.erp.business.entity.BizEcommerceOutboundTransport;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 电商出库单运输信息服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Service
public class BizEcommerceOutboundTransportService extends ServiceImpl<BizEcommerceOutboundTransportMapper, BizEcommerceOutboundTransport> {

    /**
     * 根据出库单id查询运输信息
     *
     * @param outboundId 出库单id
     * @return 运输信息列表
     */
    public List<BizEcommerceOutboundTransport> listByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOutboundTransport>()
                .eq(BizEcommerceOutboundTransport::getOutboundId, outboundId)
                .orderByAsc(BizEcommerceOutboundTransport::getSort, BizEcommerceOutboundTransport::getId));
    }

    /**
     * 根据出库单id删除运输信息
     *
     * @param outboundId 出库单id
     */
    public void removeByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<BizEcommerceOutboundTransport>()
                .eq(BizEcommerceOutboundTransport::getOutboundId, outboundId));
    }

    /**
     * 批量新增运输信息
     *
     * @param transportList 运输信息列表
     */
    public void saveBatchIfPresent(List<BizEcommerceOutboundTransport> transportList) {
        if (CollUtil.isEmpty(transportList)) {
            return;
        }
        saveBatch(transportList);
    }
}
