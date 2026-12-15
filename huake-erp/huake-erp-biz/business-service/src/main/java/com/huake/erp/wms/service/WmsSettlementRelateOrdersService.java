package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.wms.dao.WmsSettlementRelateOrdersMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 物流结算表-关联订单（出库单/快递运输单/入库单的运输方案）(WmsSettlementRelateOrders) 服务实现类
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Service("wmsSettlementRelateOrdersService")
public class WmsSettlementRelateOrdersService extends ServiceImpl<WmsSettlementRelateOrdersMapper,
        WmsSettlementRelateOrders> {

    /**
     * 查询物流结算单的关联订单
     *
     * @param settlementIdList 物流结算单ID集合
     * @return 关联订单
     */
    public List<WmsSettlementRelateOrders> listBySettlementIds(List<Long> settlementIdList) {
        if (CollUtil.isEmpty(settlementIdList)) {
            return new ArrayList<>();
        }
        return this.baseMapper.selectList(new LambdaQueryWrapper<WmsSettlementRelateOrders>()
                .in(WmsSettlementRelateOrders::getSettlementId, settlementIdList));
    }

    /**
     * 查询物流结算单的关联订单
     *
     * @param settlementId 物流结算单ID
     * @return 关联订单
     */
    public List<WmsSettlementRelateOrders> listBySettlementId(Long settlementId) {
        return this.baseMapper.selectList(new LambdaQueryWrapper<WmsSettlementRelateOrders>()
                .eq(WmsSettlementRelateOrders::getSettlementId, settlementId));
    }

    /**
     * 删除物流结算单的关联订单
     *
     * @param settlementIds 物流结算单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBySettlementId(List<Long> settlementIds) {
        this.baseMapper.delete(new LambdaQueryWrapper<WmsSettlementRelateOrders>()
                .in(WmsSettlementRelateOrders::getSettlementId, settlementIds));
    }

    /**
     * 新增物流结算单的关联订单
     *
     * @param relateOrders 关联订单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertRelateOrders(List<WmsSettlementRelateOrders> relateOrders) {
        if (CollUtil.isEmpty(relateOrders)) {
            return;
        }
        relateOrders.forEach(o -> {
            if (Objects.isNull(o.getAmount())) {
                o.setAmount(BigDecimal.ZERO);
            }
            if (StringUtils.isNotBlank(o.getCurrency()) && Objects.nonNull(o.getAmount())) {
                o.setBcAmount(CurrencyRateConvertUtil.convert(o.getCurrency(), o.getAmount()));
            }
            o.setSettlementAmount(BigDecimal.ZERO);
            o.setBcSettlementAmount(BigDecimal.ZERO);
            o.setApportionedAmount(BigDecimal.ZERO);
            o.setBcApportionedAmount(BigDecimal.ZERO);
            o.setCreateTime(new Date());
        });
        this.saveBatch(relateOrders);
    }

    /**
     * 保存物流结算单的关联订单
     *
     * @param base 物流结算单
     * @param list 关联订单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void save(WmsSettlementBase base, List<WmsSettlementRelateOrders> list) {
        // 当传入的关联订单为空时，主动清空该结算单下所有已存在的关联订单数据，确保数据一致性
        if (CollUtil.isEmpty(list)) {
            this.baseMapper.delete(new LambdaQueryWrapper<WmsSettlementRelateOrders>()
                    .eq(WmsSettlementRelateOrders::getSettlementId, base.getSettlementId()));
            return;
        }
        List<WmsSettlementRelateOrders> exists = listBySettlementId(base.getSettlementId());
        List<Long> deleteIds = exists.stream()
                .map(WmsSettlementRelateOrders::getRelateId)
                .filter(id ->
                        !list.stream()
                                .map(WmsSettlementRelateOrders::getRelateId)
                                .toList()
                                .contains(id))
                .toList();
        if (CollUtil.isNotEmpty(deleteIds)) {
            this.removeByIds(deleteIds);
        }
        list.forEach(o -> saveExtract(base, o));
        this.saveOrUpdateBatch(list);
    }

    /**
     * 保存物流结算单的关联订单-分解代码
     *
     * @param base 基本信息
     * @param o    关联订单
     */
    private void saveExtract(WmsSettlementBase base, WmsSettlementRelateOrders o) {
        if (Objects.isNull(o.getRelateId())) {
            o.setSettlementId(base.getSettlementId());
        }
        // 金额、结算金额、费用分摊额保持为空时不强制转为 0，落库为 NULL，详情页按空展示（"—"）
        // 本位币字段与源字段保持一致：源字段为空时同步置空，避免残留上一次保存的旧值
        if (o.getAmount() != null) {
            o.setBcAmount(base.getCurrencyName() == null ? o.getAmount() : CurrencyRateConvertUtil.convert(base.getCurrencyName(), o.getAmount()));
        } else {
            o.setBcAmount(null);
        }
        if (o.getSettlementAmount() != null) {
            o.setBcSettlementAmount(
                    base.getCurrencyName() == null ? o.getSettlementAmount() : CurrencyRateConvertUtil.convert(base.getCurrencyName(), o.getSettlementAmount()));
        } else {
            o.setBcSettlementAmount(null);
        }

        if (o.getApportionedAmount() != null) {
            o.setBcApportionedAmount(
                    base.getCurrencyName() == null ? o.getApportionedAmount() : CurrencyRateConvertUtil.convert(base.getCurrencyName(), o.getApportionedAmount()));
        } else {
            o.setBcApportionedAmount(null);
        }
        o.setCreateTime(new Date());
    }
}

