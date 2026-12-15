package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsOutboundDeliveryParcelGroupRelationMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroupRelation;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryParcelGroupRelationParcelRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 出库单产品与包裹组关联表 服务实现类
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Service
@Slf4j
public class WmsOutboundDeliveryParcelGroupRelationService
        extends ServiceImpl<WmsOutboundDeliveryParcelGroupRelationMapper, WmsOutboundDeliveryParcelGroupRelation>
        implements IService<WmsOutboundDeliveryParcelGroupRelation> {

    @Resource
    private WmsOutboundDeliveryParcelGroupService wmsOutboundDeliveryParcelGroupService;

    /**
     * 根据产品id查询出库单产品与包裹组关联表
     *
     * @param productIdList 出库单产品信息
     * @return 出库单产品与包裹组关联表
     */
    public List<WmsOutboundDeliveryParcelGroupRelationParcelRespVo> getRelationByProductIds(List<Long> productIdList) {
        if (CollUtil.isEmpty(productIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getRelationByProductIds(productIdList);
    }

    /**
     * 清理指定产品关联，保留还有其他有效产品的包裹组。
     *
     * @param outboundProductIds 待移除的产品行 ID
     */
    public void deleteByOutboundProductIds(List<Long> outboundProductIds) {
        if (CollUtil.isEmpty(outboundProductIds)) {
            return;
        }
        log.debug("开始清理出库产品包裹关联，productIds={}", outboundProductIds);
        LambdaQueryWrapper<WmsOutboundDeliveryParcelGroupRelation> productRelations =
                new LambdaQueryWrapper<WmsOutboundDeliveryParcelGroupRelation>()
                        .in(WmsOutboundDeliveryParcelGroupRelation::getOutboundDeliveryProductId, outboundProductIds);
        List<Long> groupIds = list(productRelations).stream()
                .map(WmsOutboundDeliveryParcelGroupRelation::getParcelGroupId).distinct().toList();
        if (groupIds.isEmpty()) {
            return;
        }
        baseMapper.delete(productRelations);
        Set<Long> remainingGroupIds = list(new LambdaQueryWrapper<WmsOutboundDeliveryParcelGroupRelation>()
                .select(WmsOutboundDeliveryParcelGroupRelation::getParcelGroupId)
                .in(WmsOutboundDeliveryParcelGroupRelation::getParcelGroupId, groupIds)).stream()
                .map(WmsOutboundDeliveryParcelGroupRelation::getParcelGroupId).collect(Collectors.toSet());
        List<Long> unusedGroupIds = groupIds.stream().filter(id -> !remainingGroupIds.contains(id)).toList();
        wmsOutboundDeliveryParcelGroupService.deleteByParcelGroupIds(unusedGroupIds);
        log.debug("已清理出库产品包裹关联，productIds={}，unusedGroupIds={}", outboundProductIds, unusedGroupIds);
    }
}
