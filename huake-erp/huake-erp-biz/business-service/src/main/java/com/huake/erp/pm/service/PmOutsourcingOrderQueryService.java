package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.vo.resp.trace.PmOutsourcingEntryTraceVo;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.pm.dao.PmOutsourcingOrderQueryMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外订单查询条件
 *
 * @author heyangyang
 * @since 2025-09-02
 */
@Slf4j
@Service
public class PmOutsourcingOrderQueryService extends ServiceImpl<PmOutsourcingOrderQueryMapper, PmOutsourcingOrder> {
    @Resource
    private BizLabelService bizLabelService;

    /**
     * 根据源单ID查询委外订单
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return 委外订单列表
     */
    public List<PmOutsourcingEntryTraceVo> getOutsourcingEntriesBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return List.of();
        }
        List<PmOutsourcingEntryTraceVo> outsourcingEntryBySourceOrderId = baseMapper.getOutsourcingEntriesBySourceOrderIds(sourceOrderIds);
        bizLabelService.setLabelByObjIds(outsourcingEntryBySourceOrderId,
                PmOutsourcingEntryTraceVo::getOrderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return outsourcingEntryBySourceOrderId;
    }
}
