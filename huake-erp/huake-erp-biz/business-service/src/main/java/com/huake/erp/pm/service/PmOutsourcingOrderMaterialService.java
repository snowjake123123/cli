package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.dao.PmOutsourcingOrderMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderMaterialUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import com.huake.erp.wms.service.inv.WmsInvCommonService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 委外订单-材料信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
@Slf4j
public class PmOutsourcingOrderMaterialService extends ServiceImpl<PmOutsourcingOrderMaterialMapper, PmOutsourcingOrderMaterial> {

    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private WmsInvCommonService wmsInvCommonService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;


    /**
     * 新增委外订单-物料信息
     *
     * @param orderId           委外订单Id
     * @param orderMaterialList 物料信息
     */
    public void insertBatch(Long orderId, List<PmOutsourcingOrderMaterialUpsertVo> orderMaterialList) {
        if (CollUtil.isEmpty(orderMaterialList)) {
            return;
        }

        // 新增的产品快照信息
        List<BizProductSpuSnapshot> spuSnapshots = Lists.newArrayList();
        // 新增的产品sku快照信息
        List<BizProductSkuSnapshot> skuSnapshots = Lists.newArrayList();

        for (PmOutsourcingOrderMaterialUpsertVo material : orderMaterialList) {
            material.setOrderId(orderId);

            // 新增产品快照信息
            BizProductSpuSnapshot spuSnapshot = new BizProductSpuSnapshot();
            BeanUtil.copyProperties(material, spuSnapshot);
            spuSnapshot.setSpuSnapshotId(IdWorker.getId());
            material.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
            spuSnapshots.add(spuSnapshot);

            // 新增产品sku快照信息
            BizProductSkuSnapshot skuSnapshot = new BizProductSkuSnapshot();
            BeanUtil.copyProperties(material, skuSnapshot);
            skuSnapshot.setSkuSnapshotId(IdWorker.getId());
            skuSnapshot.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
            material.setSkuSnapshotId(skuSnapshot.getSkuSnapshotId());
            skuSnapshots.add(skuSnapshot);
        }

        // 新增物料信息
        List<PmOutsourcingOrderMaterial> insertBatch = BeanUtil.copyToList(orderMaterialList, PmOutsourcingOrderMaterial.class);
        baseMapper.insertBatchSomeColumn(insertBatch);

        // 新增快照信息
        bizProductSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, orderId, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bizProductSkuSnapshotService.batchInsert(skuSnapshots);
    }


    /**
     * 更新生产任务单物料信息
     *
     * @param orderId      生产任务单id
     * @param materialList 物料信息
     */
    public void updateBatch(Long orderId, List<PmOutsourcingOrderMaterialUpsertVo> materialList) {
        // 删除历史数据
        deleteByOrderIds(Collections.singletonList(orderId));

        // 新增历史数据
        insertBatch(orderId, materialList);
    }

    /**
     * 根据订单id删除物料信息
     *
     * @param orderIdList 生产任务单id集合
     */
    public void deleteByOrderIds(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        LambdaQueryWrapper<PmOutsourcingOrderMaterial> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderMaterial>()
                .in(PmOutsourcingOrderMaterial::getOrderId, orderIdList);
        List<PmOutsourcingOrderMaterial> meterialList = list(queryWrapper);

        if (CollUtil.isEmpty(meterialList)) {
            return;
        }

        // 删除物料信息
        List<Long> merialIdList = meterialList.stream().map(PmOutsourcingOrderMaterial::getMaterialId).toList();
        removeBatchByIds(merialIdList);

        // 删除快照信息
        List<Long> spuSnapshotIdList = meterialList.stream().map(PmOutsourcingOrderMaterial::getSpuSnapshotId).toList();
        bizProductSpuSnapshotService.deleteByIds(spuSnapshotIdList);

        // 删除sku快照信息
        List<Long> skuSnapshotIdList = meterialList.stream().map(PmOutsourcingOrderMaterial::getSkuSnapshotId).toList();
        bizProductSkuSnapshotService.deleteByIds(skuSnapshotIdList);
    }

    /**
     * 根据订单id查询
     *
     * @param orderId 生产任务单主键id
     * @return 物料信息
     */
    public List<PmOutsourcingOrderMaterialDetailRespVo> getPmOutsourcingMaterialStockPriceByOrderId(Long orderId) {
        List<PmOutsourcingOrderMaterialDetailRespVo> result = getPmOutsourcingMaterialByOrderId(orderId);
        // 设置可用库存
        wmsInvCommonService.setAvailableStock(result, PmOutsourcingOrderMaterialDetailRespVo::getSkuPdId,
                PmOutsourcingOrderMaterialDetailRespVo::setAvailableStock);
        // 设置入库单价
        wmsInvCommonService.setEntryUnitPrice(result, PmOutsourcingOrderMaterialDetailRespVo::getSkuPdId,
                PmOutsourcingOrderMaterialDetailRespVo::setEntryUnitPrice);
        return result;
    }

    /**
     * 根据订单id查询物料信息
     *
     * @param orderId 生产任务单id
     * @return 物料信息
     */
    public List<PmOutsourcingOrderMaterialDetailRespVo> getPmOutsourcingMaterialByOrderId(Long orderId) {
        return baseMapper.getPmOutsourcingOrderMaterialByOrderId(orderId);
    }

    /**
     * 更新物料发料数量
     *
     * @param transmission 订单数量信息
     */
    public void updateMaterialReceiveMaterialQuantity(OrderQuantityTransmissionVo transmission) {
        List<PmOutsourcingOrderMaterial> dbMaterialList = getUpdateQuantity(transmission);
        if (CollUtil.isEmpty(dbMaterialList)) {
            return;
        }
        Map<Long, BigDecimal> materialIdMap = transmission.getPdNums().stream()
                .collect(Collectors.toMap(OrderQuantityTransmissionVo.PdNum::getSkuPdId, OrderQuantityTransmissionVo.PdNum::getNormalQuantity));
        for (PmOutsourcingOrderMaterial material : dbMaterialList) {
            BigDecimal receiveMaterialQuantity = material.getReceiveIssueMaterialQuantity();
            if (Objects.isNull(receiveMaterialQuantity)) {
                receiveMaterialQuantity = BigDecimal.ZERO;
            }
            material.setReceiveIssueMaterialQuantity(receiveMaterialQuantity.add(materialIdMap.get(material.getMaterialId())));
        }
        this.updateBatchById(dbMaterialList);

        // 更新委外拣配单的发料状态
        Long orderId = dbMaterialList.stream().map(PmOutsourcingOrderMaterial::getOrderId).findFirst().orElse(null);
        pmOutsourcingOrderService.updateOutsourcingIssueStatus(orderId);
    }

    /**
     * 更新物料退料数量
     *
     * @param transmission 订单数量信息
     */
    public void updateMaterialRefundMaterialQuantity(OrderQuantityTransmissionVo transmission) {
        log.info("更新物料退料数量,订单数量信息:{}", transmission);
        List<PmOutsourcingOrderMaterial> dbMaterialList = getUpdateQuantity(transmission);
        if (CollUtil.isEmpty(dbMaterialList)) {
            return;
        }
        Map<Long, BigDecimal> materialIdMap = transmission.getPdNums().stream()
                .collect(Collectors.toMap(OrderQuantityTransmissionVo.PdNum::getSkuPdId, OrderQuantityTransmissionVo.PdNum::getNormalQuantity));
        for (PmOutsourcingOrderMaterial material : dbMaterialList) {
            BigDecimal refundMaterialQuantity = material.getRefundMaterialQuantity();
            if (Objects.isNull(refundMaterialQuantity)) {
                refundMaterialQuantity = BigDecimal.ZERO;
            }
            material.setRefundMaterialQuantity(refundMaterialQuantity.add(materialIdMap.get(material.getMaterialId())));
        }
        updateBatchById(dbMaterialList);
    }

    /**
     * 按委外物料行精确调整退料累计数量。
     */
    @Transactional(rollbackFor = Exception.class)
    public void adjustRefundMaterialQuantityExact(Long outsourcingOrderId, Map<Long, BigDecimal> deltas) {
        if (outsourcingOrderId == null || CollUtil.isEmpty(deltas)) {
            return;
        }
        List<PmOutsourcingOrderMaterial> materials = baseMapper.selectByMaterialIdsForUpdate(
                new ArrayList<>(deltas.keySet()));
        if (materials.size() != deltas.size()
                || materials.stream().anyMatch(material -> !Objects.equals(outsourcingOrderId, material.getOrderId()))) {
            throw new ServiceException(WmsErrorCode.E44445);
        }
        for (PmOutsourcingOrderMaterial material : materials) {
            BigDecimal current = Objects.requireNonNullElse(material.getRefundMaterialQuantity(), BigDecimal.ZERO);
            BigDecimal target = current.add(Objects.requireNonNullElse(deltas.get(material.getMaterialId()), BigDecimal.ZERO));
            if (target.signum() < 0) {
                throw new ServiceException(WmsErrorCode.E44445);
            }
            material.setRefundMaterialQuantity(target);
        }
        updateBatchById(materials);
    }

    @Transactional(rollbackFor = Exception.class)
    public void lockExactMaterialRows(Long outsourcingOrderId, List<Long> materialIds) {
        if (outsourcingOrderId == null || CollUtil.isEmpty(materialIds)) {
            throw new ServiceException(WmsErrorCode.E44445);
        }
        List<PmOutsourcingOrderMaterial> materials = baseMapper.selectByMaterialIdsForUpdate(materialIds);
        if (materials.size() != materialIds.size()
                || materials.stream().anyMatch(material -> !Objects.equals(outsourcingOrderId, material.getOrderId()))) {
            throw new ServiceException(WmsErrorCode.E44445);
        }
    }

    /**
     * 获取更新数量
     *
     * @param transmission 订单数量信息
     * @return 更新数量
     */
    public List<PmOutsourcingOrderMaterial> getUpdateQuantity(OrderQuantityTransmissionVo transmission) {
        Long orderId = transmission.getId();
        List<OrderQuantityTransmissionVo.PdNum> materialList = transmission.getPdNums();
        log.info("更新物料数量,订单id:{},订单数量信息:{}", orderId, materialList);
        if (CollUtil.isEmpty(materialList) || Objects.isNull(orderId)) {
            return null;
        }
        List<Long> materialIdList = materialList.stream().map(OrderQuantityTransmissionVo.PdNum::getSkuPdId).toList();
        List<PmOutsourcingOrderMaterial> dbMaterialList = listByIds(materialIdList);
        if (CollUtil.isEmpty(dbMaterialList) || dbMaterialList.size() != materialList.size() ||
                dbMaterialList.stream().anyMatch(item -> !Objects.equals(item.getOrderId(), orderId))) {
            log.error("更新物料数量,信息有误, orderId:{}, dbMaterialList{}", orderId, dbMaterialList);
            throw new ServiceException(WmsErrorCode.E44445);
        }
        return dbMaterialList;
    }

}
