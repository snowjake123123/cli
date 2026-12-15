package com.huake.erp.system.service;

import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.system.dao.OrderMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 订单相关业务
 *
 * @author heyangyang
 * @since 2023-04-06
 */
@Service
public class OrderService {

    @Resource
    private OrderMapper orderMapper;

    /**
     * 判断仓库是否被入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 是否被引用
     */
    public boolean warehouseQuote(List<Long> warehouseIds) {
        Integer count = orderMapper.countWarehouse(warehouseIds);
        return Objects.nonNull(count) && count.compareTo(NumberConstants.INTEGER_ZERO) > 0;
    }

    /**
     * 判断仓库是否被其他出入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 是否被引用
     */
    public boolean warehouseOtherQuote(List<Long> warehouseIds) {
        Integer count = orderMapper.warehouseOtherQuote(warehouseIds);
        return Objects.nonNull(count) && count.compareTo(NumberConstants.INTEGER_ZERO) > 0;
    }

    /**
     * 判断仓库是否被生产入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 是否被引用
     */
    public boolean warehouseProductionQuote(List<Long> warehouseIds) {
        Integer count = orderMapper.warehouseProductionQuote(warehouseIds);
        return Objects.nonNull(count) && count.compareTo(NumberConstants.INTEGER_ZERO) > 0;
    }

    /**
     * 判断仓库是否被委外入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 是否被引用
     */
    public boolean warehousePmQuote(List<Long> warehouseIds) {
        Integer count = orderMapper.warehousePmQuote(warehouseIds);
        return Objects.nonNull(count) && count.compareTo(NumberConstants.INTEGER_ZERO) > 0;
    }
}
