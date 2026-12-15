package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizExportOrderTradeMapper;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.system.service.SysOrderClauseService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 出口订单交易信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
public class BizExportOrderTradeService extends ServiceImpl<BizExportOrderTradeMapper, BizExportOrderTrade> {

    @Resource
    private SysOrderClauseService sysOrderClauseService;

    /**
     * 交易信息
     *
     * @param exportOrdId 出口订单id
     * @param trade       交易信息
     */
    public void insert(Long exportOrdId, BizExportOrderTrade trade) {
        if (Objects.isNull(trade)) {
            return;
        }

        trade.setId(null);
        trade.setExportOdId(exportOrdId);
        save(trade);
    }

    /**
     * 根据出口订单id获取交易信息
     *
     * @param exportOrdId 出口订单id
     * @return 交易信息
     */
    public BizExportOrderTrade getTradeByExportOrdId(Long exportOrdId) {
        LambdaQueryWrapper<BizExportOrderTrade> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderTrade>()
                        .eq(BizExportOrderTrade::getExportOdId, exportOrdId);
        BizExportOrderTrade trade = getOne(queryWrapper);
        return Objects.isNull(trade) ? new BizExportOrderTrade() : trade;
    }

    /**
     * 根据出口订单id获取交易信息
     *
     * @param exportOrdIdList 出口订单id集合
     * @return 交易信息
     */
    public List<BizExportOrderTrade> getTradeByExportOrdIdList(List<Long> exportOrdIdList) {
        if (CollUtil.isEmpty(exportOrdIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<BizExportOrderTrade> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderTrade>()
                        .in(BizExportOrderTrade::getExportOdId, exportOrdIdList);
        return list(queryWrapper);
    }

    /**
     * 交易信息更新
     *
     * @param exportOrdId 订单id
     * @param trade       交易信息
     */
    public void edit(Long exportOrdId, BizExportOrderTrade trade) {
        if (Objects.isNull(trade)) {
            LambdaQueryWrapper<BizExportOrderTrade> queryWrapper =
                    new LambdaQueryWrapper<BizExportOrderTrade>()
                            .eq(BizExportOrderTrade::getExportOdId, exportOrdId);
            remove(queryWrapper);
            return;
        }
        trade.setExportOdId(exportOrdId);
        // 修改
        if (Objects.nonNull(trade.getId())) {
            updateById(trade);
            return;
        }

        // 新增
        insert(exportOrdId, trade);
    }

    /**
     * 交易信息数据校验
     *
     * @param trade 交易信息
     * @return 是否错误
     */
    public BaseResult<String> checkTrade(BizExportOrderTrade trade) {
        if (Objects.isNull(trade) || Objects.isNull(trade.getClauseId())) {
            return null;
        }
        SysOrderClause orderClause = sysOrderClauseService.getById(trade.getClauseId());
        if (Objects.isNull(orderClause)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_CLAUSE_NO_EXIST);
        }
        if (Objects.equals(orderClause.getClauseStatus(), EnableDisableEnum.DISABLE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_CLAUSE_STATUS_ERROR);
        }
        return null;
    }
}
