package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.model.system.vo.req.SysWarehouseAreaUpsertVo;
import com.huake.erp.model.system.vo.resp.SysWarehouseAreaExternalVo;
import com.huake.erp.system.dao.SysWarehouseAreaMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓库信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Service
@Slf4j
public class SysWarehouseAreaService extends ServiceImpl<SysWarehouseAreaMapper, SysWarehouseArea> {

    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private SysWarehousePositionService positionService;

    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;

    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;

    /**
     * 新增/修改 仓库区域信息
     *
     * @param upsertVo 仓库区域信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> upsert(SysWarehouseAreaUpsertVo upsertVo) {
        // 数据校验
        BaseResult<Object> result = checkData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        for (SysWarehouseArea warehouseArea : upsertVo.getWarehouseAreas()) {
            warehouseArea.setWarehouseId(upsertVo.getWarehouseId());
        }

        // 批量新增
        List<SysWarehouseArea> insertBatch = upsertVo.getWarehouseAreas().stream()
                .filter(o -> Objects.isNull(o.getWarehouseAreaId())).toList();
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
        }

        // 批量修改
        List<SysWarehouseArea> updateBatch = upsertVo.getWarehouseAreas().stream()
                .filter(o -> Objects.nonNull(o.getWarehouseAreaId())).toList();
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
            // 库区改名后联动重推所属仓位快照，保持 WMS 侧 areaName 一致
            resyncPositionsByAreaChange(updateBatch);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 库区信息变更后重推所属仓位快照到 WMS。
     *
     * @param updateBatch 本次修改的库区集合
     */
    private void resyncPositionsByAreaChange(List<SysWarehouseArea> updateBatch) {
        List<Long> areaIds = updateBatch.stream().map(SysWarehouseArea::getWarehouseAreaId).toList();
        List<SysWarehousePosition> positions = positionService.getPositionsByWarehouseAreaIds(areaIds, null);
        if (CollUtil.isEmpty(positions)) {
            return;
        }
        wmsWarehousePositionSyncService.resyncPositionsByParentChange(positions);
    }

    /**
     * 根据仓库信息获取仓库区域信息
     *
     * @param warehouseId 仓库id
     * @return 仓库区域信息
     */
    public BaseResult<List<SysWarehouseArea>> getSysWarehouseAreaByWarehouseId(Long warehouseId) {
        LambdaQueryWrapper<SysWarehouseArea> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouseArea>()
                        .eq(SysWarehouseArea::getWarehouseId, warehouseId);
        return BaseResult.ofSuccess(list(lambdaQueryWrapper));
    }

    /**
     * 根据仓库id集合获取仓库区域信息
     *
     * @param warehouseIds 仓库id集合
     * @return 仓库区域信息
     */
    public List<SysWarehouseAreaExternalVo> getSysWarehouseAreaByWarehouseIds(List<Long> warehouseIds) {
        List<SysWarehouseAreaExternalVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(warehouseIds)) {
            return result;
        }

        // 获取仓库区域信息
        LambdaQueryWrapper<SysWarehouseArea> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouseArea>()
                        .in(SysWarehouseArea::getWarehouseId, warehouseIds);
        List<SysWarehouseArea> list = list(lambdaQueryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        List<Long> areaIds = list.stream().map(SysWarehouseArea::getWarehouseAreaId).toList();
        // 获取仓库货架信息
        List<SysWarehouseShelf> shelves = sysWarehouseShelfService.getSysWarehouseShelfByAreaIds(areaIds);
        Map<Long, List<SysWarehouseShelf>> areaGroupMap =
                shelves.stream().collect(Collectors.groupingBy(SysWarehouseShelf::getWarehouseAreaId));

        // 关联仓库区域和货架信息
        for (SysWarehouseArea sysWarehouseArea : list) {
            SysWarehouseAreaExternalVo externalVo = new SysWarehouseAreaExternalVo();
            BeanUtil.copyProperties(sysWarehouseArea, externalVo);
            externalVo.setWarehouseShelves(
                    areaGroupMap.getOrDefault(sysWarehouseArea.getWarehouseAreaId(), Lists.newArrayList())
            );
            result.add(externalVo);
        }
        return result;
    }

    /**
     * 根据仓库id集合获取区域编码数量
     *
     * @param idList 仓库id集合
     * @return 仓库区域数量
     */
    public Long countAreaByPositionIds(List<Long> idList) {
        LambdaQueryWrapper<SysWarehouseArea> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouseArea>()
                        .in(SysWarehouseArea::getWarehouseId, idList);
        return count(lambdaQueryWrapper);
    }

    /**
     * 批量删除区域信息
     *
     * @param areaIds 区域id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return BaseResult.ofSuccess();
        }
        // 获取区域下的货架数量
        Long count = sysWarehouseShelfService.countShelfByAreaIds(areaIds);
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            //获取区域中所有仓位
            List<SysWarehousePosition> positions = positionService.getPositionsByWarehouseAreaIds(areaIds, null);
            if (CollUtil.isNotEmpty(positions)) {
                //判断仓库区域中的仓位是否存在库存和引用关系
                List<Long> positionIds = positions.stream().map(SysWarehousePosition::getId).toList();
                if (positionService.positionIsAvailableProduct(positionIds)) {
                    log.info("==========仓位存在库存===============");
                    return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_EXISTS_PRODUCT);
                }
                //判断仓位是否存在入库单，出库单引用关系
                if (positionService.positionIsRelatedOrder(positionIds)) {
                    log.info("==========仓位存在入库单，出库单引用关系===============");
                    return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_EXISTS_POSITION_RELATED_ORDER);
                }
                //删除仓位
                positionService.remove(new LambdaQueryWrapper<SysWarehousePosition>().in(SysWarehousePosition::getWarehouseAreaId, areaIds));
                //删除仓位关联
                positionService.deleteRelateOrder(positionIds);
                // 联动登记 WMS 仓位快照删除派发，避免 WMS 侧仓位残留
                wmsWarehousePositionSyncService.deletePositions(positionIds);
            }
            //删除货架
            sysWarehouseShelfService.remove(new LambdaQueryWrapper<SysWarehouseShelf>().in(SysWarehouseShelf::getWarehouseAreaId, areaIds));
        }


        return BaseResult.ofSuccess(removeBatchByIds(areaIds));
    }


    /**
     * 新增数据校验
     *
     * @param upsertVo 区域新增传递信息
     * @return 是否有误
     */
    private BaseResult<Object> checkData(SysWarehouseAreaUpsertVo upsertVo) {
        SysWarehouse warehouse = sysWarehouseService.getById(upsertVo.getWarehouseId());
        // 判断仓库信息是否正确
        if (Objects.isNull(warehouse)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_NOT_EXISTS);
        }
        ErrorCodeModel operatingResult = sysWarehouseService.isOperating(upsertVo.getWarehouseId());
        if (Objects.nonNull(operatingResult)) {
            throw new ServiceException(operatingResult);
        }
        // 判断是否启用仓位 只有启用仓位才能增加区域信息
        if (!Objects.equals(warehouse.getPositionManagement(), NumberConstants.INTEGER_ZERO)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_MANAGEMENT_ERROR);
        }

        // 判断编码是否重复
        Map<String, List<SysWarehouseArea>> areaCode =
                upsertVo.getWarehouseAreas().stream().collect(Collectors.groupingBy(SysWarehouseArea::getAreaCode));
        for (Map.Entry<String, List<SysWarehouseArea>> entry : areaCode.entrySet()) {
            if (entry.getValue().size() > NumberConstants.INTEGER_ONE) {
                return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_CODE_REPEAT);
            }
        }

        return null;
    }
}
