package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.product.dao.PdInfoInventoryMapper;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.vo.req.PdInfoInventoryUpsertVo;
import com.huake.erp.product.vo.resp.PdInfoInventoryRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 产品库存设置信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Service
@Slf4j
public class PdInfoInventoryService extends ServiceImpl<PdInfoInventoryMapper, PdInfoInventory> {

    @Resource
    private SysWarehouseService sysWarehouseService;

    /**
     * 新增设置信息表
     *
     * @param pdId      产品id
     * @param inventory 产品库存信息
     */
    public void insert(Long pdId, PdInfoInventoryUpsertVo inventory) {
        if (Objects.isNull(inventory)) {
            return;
        }
        PdInfoInventory insert = new PdInfoInventory();
        BeanUtil.copyProperties(inventory, insert);
        insert.setPdId(pdId);
        insert.setTenantId(SecurityUtil.getSimpleUser().getTenantId());
        if (Objects.isNull(insert.getInWarehouseType())) {
            insert.setInWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        }
        if (Objects.isNull(insert.getOutWarehouseType())) {
            insert.setOutWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        }
        // 设置默认比例信息
        defaultProportion(insert);
        save(insert);
    }

    /**
     * 更新设置信息表
     *
     * @param pdId      产品id
     * @param inventory 产品库存信息
     */
    public void edit(Long pdId, PdInfoInventoryUpsertVo inventory) {
        if (Objects.isNull(inventory)) {
            return;
        }
        PdInfoInventory pdInfoInventory = getInventoryByPdId(pdId);
        if (Objects.isNull(pdInfoInventory)) {
            insert(pdId, inventory);
            return;
        }
        PdInfoInventory update = new PdInfoInventory();
        BeanUtil.copyProperties(inventory, update);
        if (Objects.isNull(update.getInWarehouseType())) {
            update.setInWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        }
        if (Objects.isNull(update.getOutWarehouseType())) {
            update.setOutWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        }
        update.setId(pdInfoInventory.getId());

        // 设置默认比例信息
        defaultProportion(update);

        updateById(update);
    }

    /**
     * 根据产品id获取产品库存数据
     *
     * @param pdId 产品id
     * @return 产品库存信息
     */
    public PdInfoInventory getInventoryByPdId(Long pdId) {
        LambdaQueryWrapper<PdInfoInventory> queryWrapper = new LambdaQueryWrapper<PdInfoInventory>()
                .eq(PdInfoInventory::getPdId, pdId);
        return getOne(queryWrapper);
    }


    /**
     * 根据产品id获取产品库存数据
     *
     * @param pdIds 产品ids
     * @return 产品库存信息
     */
    public List<PdInfoInventory> getInventoryByPdIds(List<Long> pdIds) {
        if (pdIds.isEmpty()) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PdInfoInventory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(PdInfoInventory::getPdId, pdIds);
        return super.list(queryWrapper);
    }

    /**
     * 批量修改产品效期开关，仅更新实际发生变化的数据。
     *
     * @param pdIds 产品 ID 集合
     * @param expiryEnabled 是否启用效期管理
     * @return 实际发生变化的产品 ID 集合
     */
    public List<Long> batchUpdateExpiryEnabled(List<Long> pdIds, Integer expiryEnabled) {
        if (pdIds == null || pdIds.isEmpty() || expiryEnabled == null) {
            return Lists.newArrayList();
        }
        List<Long> distinctPdIds = pdIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctPdIds.isEmpty()) {
            return Lists.newArrayList();
        }

        Map<Long, PdInfoInventory> inventoryByPdId = new HashMap<>();
        getInventoryByPdIds(distinctPdIds).forEach(inventory -> inventoryByPdId.put(inventory.getPdId(), inventory));
        List<Long> existingChangedPdIds = distinctPdIds.stream()
                .filter(inventoryByPdId::containsKey)
                .filter(pdId -> !Objects.equals(
                        Objects.requireNonNullElse(inventoryByPdId.get(pdId).getExpiryEnabled(), NumberConstants.ZERO),
                        expiryEnabled))
                .toList();

        if (!existingChangedPdIds.isEmpty()) {
            // 使用 Wrapper 仅更新目标字段，避免 ALWAYS 策略字段被空实体覆盖。
            update(new LambdaUpdateWrapper<PdInfoInventory>()
                    .in(PdInfoInventory::getPdId, existingChangedPdIds)
                    .set(PdInfoInventory::getExpiryEnabled, expiryEnabled));
        }

        List<Long> missingPdIds = distinctPdIds.stream()
                .filter(pdId -> !inventoryByPdId.containsKey(pdId))
                .toList();
        if (Objects.equals(expiryEnabled, NumberConstants.ONE) && !missingPdIds.isEmpty()) {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            List<PdInfoInventory> inserts = missingPdIds.stream()
                    .map(pdId -> buildDefaultInventory(pdId, expiryEnabled, simpleUser.getTenantId()))
                    .toList();
            saveBatch(inserts);
        } else {
            missingPdIds = Lists.newArrayList();
        }

        List<Long> changedPdIds = new ArrayList<>(existingChangedPdIds.size() + missingPdIds.size());
        changedPdIds.addAll(existingChangedPdIds);
        changedPdIds.addAll(missingPdIds);
        return changedPdIds;
    }

    /**
     * 构造缺失的产品库存默认设置。
     */
    private PdInfoInventory buildDefaultInventory(Long pdId, Integer expiryEnabled, Long tenantId) {
        PdInfoInventory inventory = new PdInfoInventory();
        inventory.setPdId(pdId);
        inventory.setExpiryEnabled(expiryEnabled);
        inventory.setTenantId(tenantId);
        inventory.setInWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        inventory.setOutWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        defaultProportion(inventory);
        return inventory;
    }

    /**
     * 设置默认比例 全检和免检的比例设置为默认100 需要在后续单据业务中使用 入库检验单 出库检验单
     *
     * @param insert 产品其他信息
     */
    private void defaultProportion(PdInfoInventory insert) {
        if (Objects.isNull(insert)) {
            return;
        }

        ArrayList<Integer> inspectionMethods =
                Lists.newArrayList(WmsInspectionTypeEnum.ALL_INSPECTION.getValue(),
                        WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        // 入库抽检比例
        if (inspectionMethods.contains(insert.getInWarehouseType())) {
            insert.setInWarehouseProportion(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
        }

        // 出库抽检比例
        if (inspectionMethods.contains(insert.getOutWarehouseType())) {
            insert.setOutWarehouseProportion(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
        }
    }

    /**
     * 组装产品库存及效期设置响应。
     *
     * @param pdId 产品 ID
     * @return 产品库存及效期设置
     */
    public PdInfoInventoryRespVo getInventoryRespVo(Long pdId) {
        PdInfoInventoryRespVo response = new PdInfoInventoryRespVo();
        PdInfoInventory inventory = getInventoryByPdId(pdId);
        if (Objects.isNull(inventory)) {
            response.setExpiryEnabled(NumberConstants.ZERO);
            return response;
        }
        BeanUtil.copyProperties(inventory, response);
        response.setExpiryEnabled(Objects.requireNonNullElse(inventory.getExpiryEnabled(), NumberConstants.ZERO));
        if (JHLongUtil.isNotNullOrZero(inventory.getWarehouseId())) {
            SysWarehouse warehouse = sysWarehouseService.getById(inventory.getWarehouseId());
            response.setWarehouseName(Optional.ofNullable(warehouse).map(SysWarehouse::getWarehouseName)
                    .orElse(StrUtil.EMPTY));
        }
        return response;
    }

    /**
     * 校验效期开关参数。
     *
     * @param expiryEnabled 是否启用效期管理
     */
    public void validateExpiryEnabled(Integer expiryEnabled) {
        if (expiryEnabled != null
                && !Objects.equals(expiryEnabled, NumberConstants.ZERO)
                && !Objects.equals(expiryEnabled, NumberConstants.ONE)) {
            throw new ServiceException(ProductErrorCode.PD_EXPIRY_ENABLED_INVALID);
        }
    }

}
