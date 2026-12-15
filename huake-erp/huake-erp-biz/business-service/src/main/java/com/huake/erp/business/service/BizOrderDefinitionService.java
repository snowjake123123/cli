package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizOrderDefinitionMapper;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 销售订单译文信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Service
public class BizOrderDefinitionService extends ServiceImpl<BizOrderDefinitionMapper, BizOrderDefinition> implements IService<BizOrderDefinition> {

    /**
     * 新增/修改释义信息
     *
     * @param orderId      销售订单id
     * @param billTypeEnum 类型
     * @param definition   释义信息
     */
    @SuppressWarnings("unchecked")
    public void upsert(Long orderId, BizSourceBillTypeEnum billTypeEnum, BizOrderDefinition definition) {
        if (Objects.isNull(definition)) {
            return;
        }

        BizOrderDefinition definitionUpsert = getDefinition(orderId);
        if (Objects.isNull(definitionUpsert)) {
            definition.setOrderId(orderId);
            definition.setOrderType(billTypeEnum.getValue());
            save(definition);
        } else {
            CopyOptions copyOptions = CopyOptions.create().setIgnoreProperties(BizOrderDefinition::getDefinitionId);
            BeanUtil.copyProperties(definition, definitionUpsert, copyOptions);
            updateById(definitionUpsert);
        }
    }

    /**
     * 获取释义信息，如果不存在则返回默认释义信息
     *
     * @param orderId 销售订单id
     * @return 释义信息
     */
    public BizOrderDefinition getDefinitionOrDefault(Long orderId) {
        BizOrderDefinition definition = getDefinition(orderId);
        if (Objects.isNull(definition)) {
            definition = new BizOrderDefinition();
        }
        return definition;
    }

    /**
     * 根据订单id获取释义信息
     *
     * @param orderId 销售订单id
     * @return 释义信息
     */
    public BizOrderDefinition getDefinition(Long orderId) {
        LambdaQueryWrapper<BizOrderDefinition> queryWrapper = new LambdaQueryWrapper<BizOrderDefinition>()
                .eq(BizOrderDefinition::getOrderId, orderId);
        return getOne(queryWrapper);
    }

    /**
     * 根据单据id删除释义信息
     *
     * @param orderIds 单据id集合
     */
    public void deleteByBillIds(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        LambdaQueryWrapper<BizOrderDefinition> queryWrapper = new LambdaQueryWrapper<BizOrderDefinition>()
                .in(BizOrderDefinition::getOrderId, orderIds);
        remove(queryWrapper);
    }
}
