package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.model.system.enums.WarehousePositionBarcodeObjectTypeEnum;
import com.huake.erp.model.system.vo.req.SysWarehousePositionPageSelVo;
import com.huake.erp.model.system.vo.req.SysWarehousePositionSelVo;
import com.huake.erp.model.system.vo.req.SysWarehousePositionUpsertBatchVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionCodeVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionDetailRespVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionHierarchyVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionOrderHierarchyVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionPageVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysWarehousePositionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Set;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓位服务
 *
 * @author heyangyang
 * @since 2022-11-24
 */
@Slf4j
@Service
public class SysWarehousePositionService extends ServiceImpl<SysWarehousePositionMapper, SysWarehousePosition> {

    @Resource
    private SysWarehouseService sysWarehouseService;

    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;

    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;
    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;
    @Resource
    private WmsWarehousePositionInventoryService wmsWarehousePositionInventoryService;
    @Resource
    private SysWarehousePositionBarcodeService sysWarehousePositionBarcodeService;

    /**
     * 获取仓位分页展示数据
     *
     * @param pageSelVo 分页查询条件
     * @return 仓位分页展示数据
     */
    public BaseResult<Page<SysWarehousePositionPageVo>> pageWarehousePosition(SysWarehousePositionPageSelVo pageSelVo) {
        Page<SysWarehousePositionPageVo> page =
                new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        pageSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.pagewp(page, pageSelVo));
    }

    /**
     * 更改仓位启用/禁用状态
     *
     * @param enableOrDisableReqVo 需要更改状态的仓位数据
     * @return 更改仓位状态的数量
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> availableStatus(EnableOrDisableReqVo enableOrDisableReqVo) {
        if (CollUtil.isEmpty(enableOrDisableReqVo.getIdList())) {
            return BaseResult.ofSuccess();
        }
        // 禁用需要校验仓位上是否存在库存 存在库存不允许禁用
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), enableOrDisableReqVo.getStatus())
                && wmsWarehousePositionInventoryService.hasPositionInventory(enableOrDisableReqVo.getIdList())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_AVAILABLE_PRODUCT_NOT_EDIT_WAREHOUSE_TYPE);
        }
        // 禁用前校验 WMS 活跃分配（已分配未拣或已拣待出库的占用），存在时不允许禁用
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), enableOrDisableReqVo.getStatus())
                && wmsWarehousePositionInventoryService.hasPositionActiveAllocation(enableOrDisableReqVo.getIdList())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_ACTIVE_ALLOCATION_NOT_DISABLE);
        }
        SysWarehousePosition position = new SysWarehousePositionSelVo();
        position.setStatus(enableOrDisableReqVo.getStatus());
        Integer updated = baseMapper.updateByPrimaryKeySelective(position, enableOrDisableReqVo.getIdList());
        // 仓位停用时位置条码保留历史并置为停用；重新启用时恢复历史条码
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), enableOrDisableReqVo.getStatus())) {
            sysWarehousePositionBarcodeService.disableByObjectIds(
                    WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), enableOrDisableReqVo.getIdList());
        } else {
            sysWarehousePositionBarcodeService.enableByObjectIds(
                    WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), enableOrDisableReqVo.getIdList());
        }
        wmsWarehousePositionSyncService.syncPositionStatus(listByIds(enableOrDisableReqVo.getIdList()));
        return BaseResult.ofSuccess(updated);
    }


    /**
     * 根据仓位id获取仓位信息
     *
     * @param id 主键id
     * @return 仓位数据
     */
    public BaseResult<SysWarehousePositionPageVo> getSysWarehousePositionById(Long id) {
        Page<SysWarehousePositionPageVo> page = new Page<>(1, 1);
        SysWarehousePositionPageSelVo sysWarehousePositionSel = new SysWarehousePositionPageSelVo();
        sysWarehousePositionSel.setId(id);
        page = baseMapper.pagewp(page, sysWarehousePositionSel);
        if (CollUtil.isEmpty(page.getRecords())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_NOT_EXISTS);
        }
        return BaseResult.ofSuccess(page.getRecords().get(0));
    }

    /**
     * 根据仓库货架id获取仓位信息
     *
     * @param shelfId 仓库货架id
     * @return 仓位信息
     */
    public BaseResult<List<SysWarehousePositionHierarchyVo>> getSysWarehousePositionByShelfId(Long shelfId) {
        List<SysWarehousePosition> list = getSysWarehousePositions(shelfId, null);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }

        List<SysWarehousePositionHierarchyVo> result = Lists.newArrayList();
        // 分组并组装数据
        Map<Integer, List<SysWarehousePosition>> layerMap =
                list.stream().collect(Collectors.groupingBy(SysWarehousePosition::getLayer));
        for (Map.Entry<Integer, List<SysWarehousePosition>> entry : layerMap.entrySet()) {
            SysWarehousePositionHierarchyVo hierarchyVo = new SysWarehousePositionHierarchyVo();
            hierarchyVo.setLayer(entry.getKey());
            hierarchyVo.setWarehousePositions(
                    entry.getValue().stream().map(SysWarehousePosition::getPositionCode).toList()
            );
            result.add(hierarchyVo);
        }
        result.sort((o1, o2) -> o2.getLayer() - o1.getLayer());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据仓库货架id获取仓位信息
     *
     * @param shelfId 仓库货架id
     * @return 仓位信息
     */
    public BaseResult<List<SysWarehousePositionOrderHierarchyVo>> getEnableSysWarehousePositionByShelfId(Long shelfId) {
        List<SysWarehousePosition> list = getSysWarehousePositions(shelfId, EnableDisableEnum.ENABLE.getValue());
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        List<SysWarehousePositionOrderHierarchyVo> result = Lists.newArrayList();
        // 分组并组装数据
        Map<Integer, List<SysWarehousePosition>> layerMap =
                list.stream().collect(Collectors.groupingBy(SysWarehousePosition::getLayer));
        for (Map.Entry<Integer, List<SysWarehousePosition>> entry : layerMap.entrySet()) {
            SysWarehousePositionOrderHierarchyVo hierarchyVo = new SysWarehousePositionOrderHierarchyVo();
            hierarchyVo.setLayer(entry.getKey());
            List<SysWarehousePositionCodeVo> warehousePositions = Lists.newArrayList();
            for (SysWarehousePosition sysWarehousePosition : entry.getValue()) {
                SysWarehousePositionCodeVo codeVo = new SysWarehousePositionCodeVo();
                BeanUtil.copyProperties(sysWarehousePosition, codeVo);
                warehousePositions.add(codeVo);
            }
            hierarchyVo.setWarehousePositions(warehousePositions);
            result.add(hierarchyVo);
        }
        result.sort(((o1, o2) -> o2.getLayer() - o1.getLayer()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批量新增仓位信息，按坐标差量保留存续身份。
     *
     * @param batchVo 目标货架尺寸
     * @return 仓位信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<SysWarehousePositionHierarchyVo>> batchInsert(
            SysWarehousePositionUpsertBatchVo batchVo) {
        log.info("开始调整货架仓位，shelfId={}，layer={}，number={}",
                batchVo.getWarehouseShelfId(), batchVo.getLayer(), batchVo.getNumber());
        // 判断仓库是否存在
        SysWarehouse warehouse = sysWarehouseService.getById(batchVo.getWarehouseId());
        if (Objects.isNull(warehouse)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_NOT_EXISTS);
        }
        // 仓库禁用仓位管理时不允许新增仓位
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getPositionManagement())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_MANAGEMENT_ERROR);
        }
        ErrorCodeModel operatingResult = sysWarehouseService.isOperating(batchVo.getWarehouseId());
        if (Objects.nonNull(operatingResult)) {
            throw new ServiceException(operatingResult);
        }
        // 判断仓库区域是否存在
        SysWarehouseArea warehouseArea =
                sysWarehouseAreaService.getById(batchVo.getWarehouseAreaId());
        if (Objects.isNull(warehouseArea)
                || !Objects.equals(warehouseArea.getWarehouseId(), warehouse.getWarehouseId())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_NOT_EXISTS);
        }

        // 判断仓库货架是否存在
        SysWarehouseShelf warehouseShelf =
                sysWarehouseShelfService.getById(batchVo.getWarehouseShelfId());
        if (Objects.isNull(warehouseShelf)
                || !Objects.equals(warehouseShelf.getWarehouseAreaId(), warehouseArea.getWarehouseAreaId())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_SHELF_NOT_EXISTS);
        }

        if (batchVo.getLayer() <= 0 || batchVo.getNumber() <= 0) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_SHELF_CONFIG_ERROR);
        }
        if (Objects.equals(batchVo.getLayer(), warehouseShelf.getLayer())
                && Objects.equals(batchVo.getNumber(), warehouseShelf.getNumber())) {
            return getSysWarehousePositionByShelfId(batchVo.getWarehouseShelfId());
        }
        // 同一货架并发变更必须比较原尺寸，失败时整笔回滚，不重复生成同坐标。
        boolean claimed = sysWarehouseShelfService.update(new LambdaUpdateWrapper<SysWarehouseShelf>()
                .eq(SysWarehouseShelf::getWarehouseShelfId, warehouseShelf.getWarehouseShelfId())
                .eq(SysWarehouseShelf::getLayer, warehouseShelf.getLayer())
                .eq(SysWarehouseShelf::getNumber, warehouseShelf.getNumber())
                .set(SysWarehouseShelf::getLayer, batchVo.getLayer())
                .set(SysWarehouseShelf::getNumber, batchVo.getNumber()));
        if (!claimed) {
            throw new ServiceException(AdminErrorCode.WAREHOUSE_SHELF_CONFIG_ERROR);
        }
        // 1. 以目标坐标集合计算差量，存续仓位保留原ID、条码及业务引用。
        String prefix = String.join(StringPool.DASH, warehouseArea.getAreaCode(), warehouseShelf.getShelfCode());
        List<SysWarehousePosition> desired = generatePosition(1, batchVo.getNumber(), 1, batchVo.getLayer(), batchVo, prefix);
        List<SysWarehousePosition> current = getSysWarehousePositions(batchVo.getWarehouseShelfId(), null);
        Set<String> desiredCodes = desired.stream().map(SysWarehousePosition::getPositionCode).collect(Collectors.toSet());
        Set<String> currentCodes = current.stream().map(SysWarehousePosition::getPositionCode).collect(Collectors.toSet());
        List<Long> removedPositionIds = current.stream()
                .filter(position -> !desiredCodes.contains(position.getPositionCode()))
                .map(SysWarehousePosition::getId).toList();
        List<SysWarehousePosition> insertBatch = desired.stream()
                .filter(position -> !currentCodes.contains(position.getPositionCode())).toList();
        // 2. 只校验将被删除的仓位，保留坐标上的库存不应阻止其他坐标缩减。
        if (!removedPositionIds.isEmpty()) {
            if (positionIsAvailableProduct(removedPositionIds)) {
                throw new ServiceException(AdminErrorCode.EXISTS_POSITION_EXISTS_PRODUCT);
            }
            if (positionIsRelatedOrder(removedPositionIds)) {
                throw new ServiceException(AdminErrorCode.EXISTS_POSITION_RELATED_ORDER);
            }
            remove(new LambdaQueryWrapper<SysWarehousePosition>().in(SysWarehousePosition::getId, removedPositionIds));
            deleteRelateOrder(removedPositionIds);
            sysWarehousePositionBarcodeService.deleteByObjectIds(
                    WarehousePositionBarcodeObjectTypeEnum.POSITION.getValue(), removedPositionIds);
        }
        // 3. 只新增差集，不重新生成交集ID；纯缩层及相同配置不视为新增失败。
        if (!insertBatch.isEmpty()) {
            saveBatch(insertBatch);
            sysWarehousePositionBarcodeService.generateForNewPositions(insertBatch);
        }
        wmsWarehousePositionSyncService.replacePositions(removedPositionIds, insertBatch);
        log.info("货架仓位差量已登记，shelfId={}，removedCount={}，addedCount={}",
                batchVo.getWarehouseShelfId(), removedPositionIds.size(), insertBatch.size());
        return getSysWarehousePositionByShelfId(batchVo.getWarehouseShelfId());
    }

    /**
     * 根据货架id查询仓位数量
     *
     * @param shelfIds 货架id集合
     * @return 仓位的数量
     */
    public Long countPositionByShelfIds(List<Long> shelfIds) {
        if (CollUtil.isEmpty(shelfIds)) {
            return NumberConstants.LONG_ZERO;
        }

        LambdaQueryWrapper<SysWarehousePosition> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehousePosition>()
                        .in(SysWarehousePosition::getWarehouseShelfId, shelfIds);
        return count(lambdaQueryWrapper);
    }

    /**
     * 生产仓位信息
     *
     * @param startNumber 仓位开始数量
     * @param endNumber   仓位结束数量
     * @param startLayer  仓位等级数开始
     * @param endLayer    仓位层级数结束
     * @param batchVo     传递的参数
     * @param codePrefix  编码前缀
     * @return 仓位信息
     */
    private List<SysWarehousePosition> generatePosition(Integer startNumber,
                                                        Integer endNumber,
                                                        Integer startLayer,
                                                        Integer endLayer,
                                                        SysWarehousePositionUpsertBatchVo batchVo,
                                                        String codePrefix) {
        List<SysWarehousePosition> positions = Lists.newArrayList();
        for (int i = startLayer; i <= endLayer; i++) {
            for (int j = startNumber; j <= endNumber; j++) {
                String code = String.join(StringPool.DASH, codePrefix, String.valueOf(i), String.valueOf(j));
                positions.add(assemblePosition(code, i, batchVo));
            }
        }
        return positions;
    }

    /**
     * 生成仓位信息
     *
     * @param code                           仓位编码
     * @param layer                          仓位层级
     * @param warehousePositionUpsertBatchVo 仓库、区域、货架等信息
     * @return 仓位信息
     */
    private SysWarehousePosition assemblePosition(String code, int layer,
                                                  SysWarehousePositionUpsertBatchVo warehousePositionUpsertBatchVo) {
        SysWarehousePosition position = new SysWarehousePosition();
        BeanUtil.copyProperties(warehousePositionUpsertBatchVo, position);
        position.setPositionCode(code);
        position.setLayer(layer);
        position.setStatus(EnableDisableEnum.ENABLE.getValue());

        SecurityUserInfo user = SecurityUtil.getUser();
        position.setCreateBy(user.getUserId());
        position.setCreateTime(new Date());
        position.setTenantId(user.getTenantId());
        return position;
    }

    /**
     * 跟进货架id获取仓位信息
     *
     * @param shelfId 货架id
     * @return 仓位信息
     */
    public List<SysWarehousePosition> getSysWarehousePositions(Long shelfId, Integer status) {
        LambdaQueryWrapper<SysWarehousePosition> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehousePosition>()
                        .eq(SysWarehousePosition::getWarehouseShelfId, shelfId)
                        .orderByAsc(SysWarehousePosition::getId);
        if (Objects.nonNull(status)) {
            lambdaQueryWrapper.eq(SysWarehousePosition::getStatus, status);
        }
        return list(lambdaQueryWrapper);
    }

    public List<SysWarehousePosition> getPositionsByWarehouseAreaIds(List<Long> warehouseAreaIds, Integer status) {
        LambdaQueryWrapper<SysWarehousePosition> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehousePosition>()
                        .in(SysWarehousePosition::getWarehouseAreaId, warehouseAreaIds)
                        .orderByAsc(SysWarehousePosition::getId);
        if (Objects.nonNull(status)) {
            lambdaQueryWrapper.eq(SysWarehousePosition::getStatus, status);
        }
        return list(lambdaQueryWrapper);
    }

    public boolean positionIsAvailableProduct(List<Long> positionIds) {
        return wmsWarehousePositionInventoryService.hasPositionInventory(positionIds);
    }

    public boolean positionIsRelatedOrder(List<Long> positionIds) {
        if (CollUtil.isEmpty(positionIds)) {
            return false;
        }
        return baseMapper.positionIsRelatedEntry(positionIds) > 0 || baseMapper.positionIsRelatedOther(positionIds) > 0;
    }

    public void deleteRelateOrder(List<Long> positionIds) {
        //删除未完成入库单引用关系
        baseMapper.deleteRelateEntryOrder(positionIds);
        //删除未完成其他出入库单引用关系
        baseMapper.deleteRelateOtherOrder(positionIds);
        baseMapper.deleteRelateOtherOutOrder(positionIds);
        //删除未完成调拨入库单引用关系
        baseMapper.deleteRelateTransferInOrder(positionIds);
    }

    public List<SysWarehousePositionRespVo> selectRespByIds(List<Long> posIds) {
        if (CollUtil.isEmpty(posIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectRespByIds(posIds);
    }


    public List<SysWarehousePositionDetailRespVo> selectDetailRespByIds(List<Long> posIds) {
        if (CollUtil.isEmpty(posIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectDetailRespByIds(posIds);
    }
}
