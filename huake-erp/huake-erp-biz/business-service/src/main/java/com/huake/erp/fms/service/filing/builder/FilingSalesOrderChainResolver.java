package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsSalesOrderRelMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 解析备案票关联的电子报关单及出口订单。
 *
 * <p>关联链:票(备案库 customs_no)→ 电子报关单(fms_tax_refund_customs_declaration,按
 * customs_no 查有效报关单)→ 销售订单关系(fms_tax_refund_customs_sales_order_rel,AUTO/MANUAL
 * 匹配结果,一票可多订单)→ 出口订单(biz_export_order_base)。</p>
 *
 * <p>电子报关单匹配/换绑销售订单时本链结果变化,四类资料的行集合随之整体变化——
 * 方案 B 下由重建自动感知,无需电子报关单模块埋点。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Component
public class FilingSalesOrderChainResolver {

    @Resource
    private FmsTaxRefundCustomsDeclarationMapper customsDeclarationMapper;
    @Resource
    private FmsTaxRefundCustomsSalesOrderRelMapper salesOrderRelMapper;
    @Resource
    private BizExportOrderBaseMapper exportOrderBaseMapper;

    /**
     * 解析该票当前匹配的全部有效出口订单。
     *
     * @param filing 备案库主表行
     * @return 出口订单列表;票无电子报关单或未匹配订单时为空列表
     */
    public List<BizExportOrderBase> resolveExportOrders(FmsTaxRefundFiling filing) {
        FmsTaxRefundCustomsDeclaration declaration = resolveDeclaration(filing);
        if (declaration == null) {
            return Collections.emptyList();
        }
        List<Long> orderIds = salesOrderRelMapper.selectByDeclarationId(filing.getOrgId(), declaration.getId())
                .stream()
                .map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        return exportOrderBaseMapper.selectList(new LambdaQueryWrapper<BizExportOrderBase>()
                .eq(BizExportOrderBase::getOrgId, filing.getOrgId())
                .in(BizExportOrderBase::getId, orderIds));
    }

    /**
     * 按备案票的组织和报关单号查询有效的电子报关单。
     *
     * @return 电子报关单;票无电子报关单时为 null
     */
    public FmsTaxRefundCustomsDeclaration resolveDeclaration(FmsTaxRefundFiling filing) {
        return customsDeclarationMapper.selectByCustomsNo(filing.getOrgId(), filing.getCustomsNo());
    }
}
