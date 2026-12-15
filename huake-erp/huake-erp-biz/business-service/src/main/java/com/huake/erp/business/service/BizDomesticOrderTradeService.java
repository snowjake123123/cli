package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizDomesticOrderTradeMapper;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.vo.req.BizDomesticOrderTradeAdd;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.system.service.SysOrderClauseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 内销订单交易信息服务实现类
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Service
@Slf4j
public class BizDomesticOrderTradeService extends ServiceImpl<BizDomesticOrderTradeMapper, BizDomesticOrderTrade> {

    @Resource
    private SysOrderClauseService sysOrderClauseService;


    /**
     * 新增内销订单的交易信息
     *
     * @param orderTrade 订单交易信息
     * @param orderId    订单id
     */
    public void addTradeWithOrder(BizDomesticOrderTradeAdd orderTrade, long orderId) {
        BizDomesticOrderTrade bizDomesticOrderTrade = new BizDomesticOrderTrade();
        BeanUtil.copyProperties(orderTrade, bizDomesticOrderTrade);
        bizDomesticOrderTrade.setOrderId(orderId);
        baseMapper.insert(bizDomesticOrderTrade);
    }

    /**
     * 修改内销订单的交易信息
     *
     * @param orderTrade 交易信息变更对象
     */
    public void updateTrade(BizDomesticOrderTradeAdd orderTrade) {
        BizDomesticOrderTrade bizDomesticOrderTrade = new BizDomesticOrderTrade();
        BeanUtil.copyProperties(orderTrade, bizDomesticOrderTrade);
        baseMapper.updateById(bizDomesticOrderTrade);
    }

    /**
     * 删除内销订单的交易信息
     *
     * @param ids 订单id列表
     */
    public void delTradeWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizDomesticOrderTrade>().in(BizDomesticOrderTrade::getOrderId, ids));
    }

    /**
     * 实时更新订单交易信息
     *
     * @param id 订单id
     */
    public void frozenData(Long id) {
        List<BizDomesticOrderTrade> orderTrades = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderTrade>()
                .eq(BizDomesticOrderTrade::getOrderId, id));

        //获取所有订单信息
        List<Long> clauseIds = orderTrades.stream().map(BizDomesticOrderTrade::getClauseId)
                .toList();
        if (CollUtil.isNotEmpty(clauseIds)) {
            List<SysOrderClause> sysOrderClauses = sysOrderClauseService.listByIds(clauseIds);
            for (BizDomesticOrderTrade orderTrade : orderTrades) {
                for (SysOrderClause sysOrderClause : sysOrderClauses) {
                    if (sysOrderClause.getClauseId().equals(orderTrade.getClauseId())) {
                        orderTrade.setClauseName(sysOrderClause.getClauseName());
                        orderTrade.setClauseContent(sysOrderClause.getClauseContent());
                    }
                }
            }
        }

        updateBatchById(orderTrades);
    }

    /**
     * 根据订单id查询交易信息
     *
     * @param orderId 订单id
     * @return 交易信息对象
     */
    public BizDomesticOrderTrade getTradeByOrderId(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizDomesticOrderTrade>()
                .eq(BizDomesticOrderTrade::getOrderId, orderId));
    }
}
