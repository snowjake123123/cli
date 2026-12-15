package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.model.system.vo.req.SysWarehouseShelfUpsertVo;
import com.huake.erp.system.dao.SysWarehouseShelfMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓库货架信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Service
@Slf4j
public class SysWarehouseShelfService extends ServiceImpl<SysWarehouseShelfMapper, SysWarehouseShelf> {

    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;
    @Resource
    private SysWarehouseService sysWarehouseService;

    @Resource
    private SysWarehousePositionService sysWarehousePositionService;

    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;

    /**
     * 新增/修改 仓库货架信息
     *
     * @param upsertVo 仓库货架信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> upsert(SysWarehouseShelfUpsertVo upsertVo) {
        BaseResult<Object> result = checkData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        for (SysWarehouseShelf warehouseShelf : upsertVo.getWarehouseShelves()) {
            warehouseShelf.setWarehouseAreaId(upsertVo.getWarehouseAreaId());
        }

        // 批量新增
        List<SysWarehouseShelf> insertBatch = upsertVo.getWarehouseShelves().stream()
                .filter(o -> Objects.isNull(o.getWarehouseShelfId()))
                .toList();
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
        }

        // 批量更新
        List<SysWarehouseShelf> updateBatch = upsertVo.getWarehouseShelves().stream()
                .filter(o -> Objects.nonNull(o.getWarehouseShelfId()))
                .toList();
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
            // 货架改名后联动重推所属仓位快照，保持 WMS 侧 shelfName 一致
            resyncPositionsByShelfChange(updateBatch);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 货架信息变更后重推所属仓位快照到 WMS。
     *
     * @param updateBatch 本次修改的货架集合
     */
    private void resyncPositionsByShelfChange(List<SysWarehouseShelf> updateBatch) {
        List<Long> shelfIds = updateBatch.stream().map(SysWarehouseShelf::getWarehouseShelfId).toList();
        List<SysWarehousePosition> positions = sysWarehousePositionService
                .list(new LambdaQueryWrapper<SysWarehousePosition>()
                        .in(SysWarehousePosition::getWarehouseShelfId, shelfIds));
        if (CollUtil.isEmpty(positions)) {
            return;
        }
        wmsWarehousePositionSyncService.resyncPositionsByParentChange(positions);
    }

    /**
     * 根据仓库区域id获取仓库货架信息
     *
     * @param warehouseAreaId 仓库区域id
     * @return 仓库货架信息
     */
    public BaseResult<List<SysWarehouseShelf>> getSysWarehouseAreaByWarehouseAreaId(Long warehouseAreaId) {
        LambdaQueryWrapper<SysWarehouseShelf> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouseShelf>()
                        .eq(SysWarehouseShelf::getWarehouseAreaId, warehouseAreaId);
        return BaseResult.ofSuccess(list(lambdaQueryWrapper));
    }

    /**
     * 根据区域id集合获取仓库货架信息
     *
     * @param areaIds 仓库区域id集合
     * @return 仓库货架信息
     */
    public List<SysWarehouseShelf> getSysWarehouseShelfByAreaIds(List<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<SysWarehouseShelf> lambdaQueryWrapper
                = new LambdaQueryWrapper<SysWarehouseShelf>()
                .in(SysWarehouseShelf::getWarehouseAreaId, areaIds);

        return list(lambdaQueryWrapper);
    }

    /**
     * 数据校验
     *
     * @param upsertVo 货架信息
     * @return 是否有误
     */
    private BaseResult<Object> checkData(SysWarehouseShelfUpsertVo upsertVo) {
        SysWarehouseArea warehouseArea = sysWarehouseAreaService.getById(upsertVo.getWarehouseAreaId());
        // 判断仓库区域是否正常
        if (Objects.isNull(warehouseArea)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_NOT_EXISTS);
        }
        ErrorCodeModel operatingResult = sysWarehouseService.isOperating(warehouseArea.getWarehouseId());
        if (Objects.nonNull(operatingResult)) {
            throw new ServiceException(operatingResult);
        }
        // 校验编码是否正常
        Map<String, List<SysWarehouseShelf>> codeMap =
                upsertVo.getWarehouseShelves().stream().collect(Collectors.groupingBy(SysWarehouseShelf::getShelfCode));
        for (Map.Entry<String, List<SysWarehouseShelf>> entry : codeMap.entrySet()) {
            if (entry.getValue().size() > NumberConstants.INTEGER_ONE) {
                return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_SHELF_CODE_REPEAT);
            }
        }
        return null;
    }

    /**
     * 根据区域id获取货架id集合
     *
     * @param areaIds 区域id集合
     * @return 区域对应的仓位数量
     */
    public Long countShelfByAreaIds(List<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return NumberConstants.LONG_ZERO;
        }
        LambdaQueryWrapper<SysWarehouseShelf> lambdaQueryWrapper
                = new LambdaQueryWrapper<SysWarehouseShelf>()
                .in(SysWarehouseShelf::getWarehouseAreaId, areaIds);
        return count(lambdaQueryWrapper);
    }

    /**
     * 删除货架信息
     *
     * @param shelfIds 货架id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> shelfIds) {
        if (CollUtil.isEmpty(shelfIds)) {
            return BaseResult.ofSuccess();
        }

        //获取货架中所有仓位
        List<SysWarehousePosition> positions = sysWarehousePositionService
                .list(new LambdaQueryWrapper<SysWarehousePosition>()
                        .in(SysWarehousePosition::getWarehouseShelfId, shelfIds));
        if (CollUtil.isNotEmpty(positions)) {
            //判断仓库区域中的仓位是否存在库存和引用关系
            List<Long> positionIds = positions.stream().map(SysWarehousePosition::getId).toList();
            if (sysWarehousePositionService.positionIsAvailableProduct(positionIds)) {
                log.info("==========仓位存在库存===============");
                return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_SHELF_EXISTS_PRODUCT);
            }
            if (sysWarehousePositionService.positionIsRelatedOrder(positionIds)) {
                log.info("==========仓位存在入库单，出库单引用关系===============");
                return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_SHELF_EXISTS_POSITION_RELATED_ORDER);
            }
            //删除仓位
            sysWarehousePositionService.remove(new LambdaQueryWrapper<SysWarehousePosition>().in(SysWarehousePosition::getWarehouseShelfId, shelfIds));
            //删除仓位关联
            sysWarehousePositionService.deleteRelateOrder(positionIds);
            // 联动登记 WMS 仓位快照删除派发，避免 WMS 侧仓位残留
            wmsWarehousePositionSyncService.deletePositions(positionIds);
        }

        removeBatchByIds(shelfIds);
        return BaseResult.ofSuccess();
    }
}
