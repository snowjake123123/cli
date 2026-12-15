package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehousePositionBarcodeObjectTypeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysWarehouseAddVo;
import com.huake.erp.model.system.vo.req.SysWarehouseEditVo;
import com.huake.erp.model.system.vo.req.SysWarehouseExternalOrderVo;
import com.huake.erp.model.system.vo.req.SysWarehouseReqVo;
import com.huake.erp.model.system.vo.resp.SysWarehouseAreaExternalVo;
import com.huake.erp.model.system.vo.resp.SysWarehouseExternalVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysWarehouseMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysWarehouseCommonService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓库信息(SysWarehouse)表服务实现类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-23 16:04
 */
@Service
public class SysWarehouseService extends ServiceImpl<SysWarehouseMapper, SysWarehouse> {
    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;
    @Resource
    private OrderService orderService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private SysWarehouseCommonService sysWarehouseCommonService;
    @Resource
    private SysCodeRuleBillService codeRuleService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;
    @Resource
    private WmsWarehousePositionInventoryService wmsWarehousePositionInventoryService;
    @Resource
    private SysWarehousePositionBarcodeService sysWarehousePositionBarcodeService;

    /**
     * 根据仓库名列表查询仓库信息
     *
     * @param nameList 仓库名列表
     * @param orgId    组织id
     * @return 仓库信息列表
     */
    public List<SysWarehouse> findByNames(List<String> nameList, Long orgId) {
        return baseMapper.findByNames(nameList, orgId);
    }

    /**
     * 判断仓库是否正在使用
     *
     * @param warehouseId 仓库id
     * @return 是否正在使用
     */
    public BaseResult<Object> isWarehouseOperating(Long warehouseId) {
        ErrorCodeModel operating = isOperating(warehouseId);
        if (ObjectUtil.isNotNull(operating)) {
            return BaseResult.ofFail(operating);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public ErrorCodeModel isOperating(Long warehouseId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String key = RedisDataKeyEnum.WAREHOUSE_IS_OPERATING.getRealKey(user.getTenantId(),
                user.getOrgId(), warehouseId);
        if (Objects.nonNull(RedisUtil.strGet(key))) {
            return AdminErrorCode.WAREHOUSE_IS_OPERATING;
        }
        if (baseMapper.selectIsCheck(warehouseId, user.getOrgId()) > 0) {
            return AdminErrorCode.WAREHOUSE_IS_CHECK;
        }
        return null;
    }

    /**
     * 仓库编码
     *
     * @param prefix 前缀
     * @param number 数字
     * @return 生成的仓库编码
     */
    public String createCode(String prefix, int number) {
        String code = prefix + String.format("%03d", number);
        if (isCodeExists(code)) {
            return createCode(prefix, number + 1);
        }
        return code;
    }

    /**
     * 判断指定的仓库编码是否已存在
     *
     * @param code 仓库编码
     * @return 是否已存在
     */
    public boolean isCodeExists(String code) {
        LambdaQueryWrapper<SysWarehouse> wrapper = new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysWarehouse::getWarehouseCode, code.trim());
        return baseMapper.selectCount(wrapper) > 0;
    }

    /**
     * 新增仓库
     *
     * @param sysWarehouseAddVo 新增参数对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysWarehouse> save(SysWarehouseAddVo sysWarehouseAddVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<SysWarehouse> wrapper = new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, user.getOrgId())
                .and(wrapperTmp ->
                        wrapperTmp.eq(SysWarehouse::getWarehouseName, sysWarehouseAddVo.getWarehouseName().trim())
                                .or().eq(SysWarehouse::getWarehouseCode, sysWarehouseAddVo.getWarehouseCode().trim()));
        // 校验同名与同编号
        Long count = baseMapper.selectCount(wrapper);
        if (count > 0) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_NAME_CODE_EXIST);
        }
        // 保存信息
        SysWarehouse sysWarehouse = new SysWarehouse();
        BeanUtils.copyProperties(sysWarehouseAddVo, sysWarehouse);
        sysWarehouse.setWarehouseId(IdWorker.getId());
        if (ObjectUtil.isNull(sysWarehouse.getWarehouseStatus())) {
            sysWarehouse.setWarehouseStatus(EnableDisableEnum.ENABLE.getValue());
        }

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.WAREHOUSE, BizSourceBillTypeEnum.ORG_WAREHOUSE, sysWarehouse.getWarehouseId(),
                sysWarehouse.getWarehouseCode(), user.getOrgId(), user.getTenantId());
        sysWarehouse.setWarehouseCode(codeRuleService.getCodeAndValidRepeat(paramVo));
        sysWarehouse.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        sysWarehouse.setOrgId(user.getOrgId());
        baseMapper.insert(sysWarehouse);
        // 新增仓库自动生成位置条码（同事务）
        sysWarehousePositionBarcodeService.generateForNewWarehouse(sysWarehouse);
        wmsWarehousePositionSyncService.syncWarehouse(sysWarehouse);
        return BaseResult.ofSuccess(sysWarehouse);
    }

    /**
     * 批量删除仓库
     *
     * @param idList 仓库id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteSysWarehouse(List<Long> idList) {
        // 校验参数
        if (ObjectUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 判断是否存在区域 存在区域 不能删除
        Long countArea = sysWarehouseAreaService.countAreaByPositionIds(idList);
        if (!Objects.equals(countArea, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AREA_EXISTS);
        }

        // 判断仓库是否被入库单引用
        if (orderService.warehouseQuote(idList)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_WAREHOUSE_RECEIPT_QUOTE);
        }

        // 判断仓库是否被其他出入库单引用
        if (orderService.warehouseOtherQuote(idList)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_WAREHOUSE_RECEIPT_QUOTE);
        }

        // 生产入库
        if (orderService.warehouseProductionQuote(idList)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_WAREHOUSE_RECEIPT_QUOTE);
        }

        // 委外入库
        if (orderService.warehousePmQuote(idList)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_WAREHOUSE_RECEIPT_QUOTE);
        }

        // 判断仓库是否被库存余额引用
        if (isAvailableProduct(idList)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_INVENTORY_BALANCE_QUOTE);
        }

        List<SysWarehouse> warehouseList = listByIds(idList);
        List<Integer> warehouseTypeList =
                Arrays.asList(WarehouseTypeEnum.GIVEAWAYS.getValue(), WarehouseTypeEnum.DEFECTIVE.getValue());
        if (warehouseList.stream().anyMatch(warehouse -> warehouseTypeList.contains(warehouse.getWarehouseType()))) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_TYPE_NOT_REMOVE);
        }

        baseMapper.logicBatchDelete(idList);
        // 删除仓库时同步物理删除位置条码
        sysWarehousePositionBarcodeService.deleteByObjectIds(
                WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), idList);
        wmsWarehousePositionSyncService.deleteWarehouses(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改仓库信息
     *
     * @param id                 仓库id
     * @param sysWarehouseEditVo 修改参数对象
     * @return 修改完成后的仓库信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysWarehouse> updateSysWarehouse(Long id, SysWarehouseEditVo sysWarehouseEditVo) {
        // 校验数据
        SysWarehouse sysWarehouse = baseMapper.selectById(id);
        if (ObjectUtil.isEmpty(sysWarehouse)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_POSITION_NOT_EXISTS);
        }

        // 赠品和次品不能修改仓库名称
        if (Objects.equals(WarehouseTypeEnum.GIVEAWAYS.getValue(), sysWarehouse.getWarehouseType())
                || Objects.equals(WarehouseTypeEnum.DEFECTIVE.getValue(), sysWarehouse.getWarehouseType())) {
            sysWarehouseEditVo.setWarehouseName(null);
        }

        // 仓库存在库存余额，不允许修改 启用仓位管理
        if (isAvailableProduct(Collections.singletonList(id))
                && !Objects.equals(sysWarehouseEditVo.getPositionManagement(), sysWarehouse.getPositionManagement())) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_AVAILABLE_PRODUCT_NOT_EDIT_WAREHOUSE_TYPE);
        }

        // 校验名称是否重复（组织内唯一：多组织租户下各组织的默认仓同名属正常，必须限定本组织比对）
        Long count = baseMapper.selectCount(new QueryWrapper<SysWarehouse>()
                .eq("org_id", sysWarehouse.getOrgId())
                .ne("warehouse_id", id)
                .eq("warehouse_name", sysWarehouseEditVo.getWarehouseName()));
        if (count > 0) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_NAME_EXIST);
        }
        boolean positionManagementChanged = !Objects.equals(
                sysWarehouseEditVo.getPositionManagement(), sysWarehouse.getPositionManagement());
        BeanUtils.copyProperties(sysWarehouseEditVo, sysWarehouse);
        baseMapper.updateById(sysWarehouse);
        if (positionManagementChanged) {
            // 启用仓位管理切换时刷新仓库条码前缀，并停用/恢复该仓库下仓位条码
            sysWarehousePositionBarcodeService.refreshByPositionManagementSwitch(sysWarehouse);
        }
        wmsWarehousePositionSyncService.syncWarehouse(sysWarehouse);
        return BaseResult.ofSuccess(sysWarehouse);
    }

    /**
     * 查询仓库信息列表
     *
     * @param sysWarehouseReqVo 查询参数
     * @return 仓库信息列表
     */
    public BaseResult<Page<SysWarehousePageVo>> findAll(SysWarehouseReqVo sysWarehouseReqVo) {
        Page<SysWarehousePageVo> page = new Page<>(sysWarehouseReqVo.getPageNum(), sysWarehouseReqVo.getPageSize());
        sysWarehouseReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysWarehousePageVo> pageResult = baseMapper.findList(page, sysWarehouseReqVo);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(pageResult.getRecords(), SysWarehousePageVo::getWarehouseId, SysWarehousePageVo::setWarehouseName);
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 查询单条仓库信息
     *
     * @param warehouseId 仓库id
     * @return 仓库信息
     */
    public BaseResult<SysWarehousePageVo> findById(Long warehouseId) {
        // 组织参与查询条件，其它组织的仓库查不到即按无数据处理
        SysWarehousePageVo sysWarehouse = baseMapper.findById(warehouseId, SecurityUtil.getUser().getOrgId());
        if (sysWarehouse == null) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(sysWarehouse), SysWarehousePageVo::getWarehouseId, SysWarehousePageVo::setWarehouseName);
        return BaseResult.ofSuccess(sysWarehouse);
    }

    /**
     * 批量操作仓库启用或禁用
     *
     * @param idList          主键集合
     * @param warehouseStatus 操作状态
     * @return 操作是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> enableOrDisable(List<String> idList, Integer warehouseStatus) {
        if (ObjectUtil.isEmpty(idList)) {
            return BaseResult.ofFail(WmsErrorCode.PLEASE_SELECT_THE_WAREHOUSE_TO_OPERATE);
        }
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(warehouseStatus))) {
            return BaseResult.ofFail(WmsErrorCode.OPERATION_OUT_OF_RANGE);
        }
        // 启用时需要做数据校验
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouseStatus)) {
            List<SysWarehouse> warehouseList = listByIds(idList);
            if (warehouseList.stream().anyMatch(warehouse -> Objects.isNull(warehouse.getDeptId())
                    || Objects.isNull(warehouse.getWarehouseLeader()))) {
                return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_EXISTS_NULL_NOT_ENABLE);
            }
        }
        List<Long> warehouseIds = idList.stream().map(Long::valueOf).collect(Collectors.toList());
        // 禁用前校验 WMS 活跃分配（已分配未拣或已拣待出库的占用），存在时不允许禁用
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouseStatus)
                && wmsWarehousePositionInventoryService.hasWarehouseActiveAllocation(warehouseIds)) {
            return BaseResult.ofFail(AdminErrorCode.WAREHOUSE_ACTIVE_ALLOCATION_NOT_DISABLE);
        }
        baseMapper.enableOrDisable(idList, warehouseStatus);
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouseStatus)) {
            // 仓库停用时位置条码保留历史并置为停用
            sysWarehousePositionBarcodeService.disableByObjectIds(
                    WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), warehouseIds);
        } else {
            // 仓库重新启用时恢复其历史位置条码
            sysWarehousePositionBarcodeService.enableByObjectIds(
                    WarehousePositionBarcodeObjectTypeEnum.WAREHOUSE.getValue(), warehouseIds);
        }
        wmsWarehousePositionSyncService.syncWarehouseStatus(listByIds(idList));
        return BaseResult.ofSuccess();
    }

    /**
     * 获取当前组织的所有仓库信息
     *
     * @return 仓库信息
     */
    public BaseResult<List<SysWarehouse>> getAll() {
        LambdaQueryWrapper<SysWarehouse> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouse>()
                        .eq(SysWarehouse::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(SysWarehouse::getIsShow, Boolean.TRUE)
                        .orderByDesc(SysWarehouse::getWarehouseId);
        return BaseResult.ofSuccess(list(lambdaQueryWrapper));
    }

    /**
     * 仓库列表数据返回(仓位左侧列表菜单使用)
     *
     * @return 仓库/区域/货架信息
     */
    public BaseResult<List<SysWarehouseExternalVo>> listAll() {
        List<SysWarehouseExternalVo> result = com.google.common.collect.Lists.newArrayList();
        // 当前组织的所有仓库信息
        LambdaQueryWrapper<SysWarehouse> lambdaQueryWrapper =
                new LambdaQueryWrapper<SysWarehouse>()
                        .eq(SysWarehouse::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(SysWarehouse::getIsShow, Boolean.TRUE);
        List<SysWarehouse> list = list(lambdaQueryWrapper);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(result);
        }

        // 查询仓库信息对应的区域信息
        List<Long> warehouseIds = list.stream().map(SysWarehouse::getWarehouseId).toList();
        List<SysWarehouseAreaExternalVo> areaExternals =
                sysWarehouseAreaService.getSysWarehouseAreaByWarehouseIds(warehouseIds);
        Map<Long, List<SysWarehouseAreaExternalVo>> areaGroupMap =
                areaExternals.stream().collect(Collectors.groupingBy(SysWarehouseAreaExternalVo::getWarehouseId));

        // 设置仓库下的区域信息
        for (SysWarehouse warehouse : list) {
            SysWarehouseExternalVo sysWarehouseExternalVo = new SysWarehouseExternalVo();
            BeanUtil.copyProperties(warehouse, sysWarehouseExternalVo);
            sysWarehouseExternalVo.setWarehouseAreaExternals(
                    areaGroupMap.getOrDefault(warehouse.getWarehouseId(), Lists.newArrayList())
            );
            result.add(sysWarehouseExternalVo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 订单查询可以使用的仓库信息 (启用仓位管理：是  仓库状态：启用)
     *
     * @param warehouseType          仓库类型
     * @param excludingFactoryDirect
     * @return 仓库信息列表
     */
    public BaseResult<List<SysWarehouse>> externalOrderAll(Integer warehouseType, Boolean excludingFactoryDirect) {
        SysWarehouseExternalOrderVo sysWarehouseExternalOrderVo = new SysWarehouseExternalOrderVo();
        sysWarehouseExternalOrderVo.setWarehouseType(warehouseType);
        if (BooleanUtil.isTrue(excludingFactoryDirect)) {
            sysWarehouseExternalOrderVo.setWarehouseTypeList(Lists.newArrayList(WarehouseTypeEnum.STANDARD.getValue(),
                    WarehouseTypeEnum.GIVEAWAYS.getValue(), WarehouseTypeEnum.DEFECTIVE.getValue()));
        }
        return BaseResult.ofSuccess(externalOrderAllData(sysWarehouseExternalOrderVo));
    }

    /**
     * 订单查询可以使用的仓库信息 (启用仓位管理：是  仓库状态：启用)
     *
     * @param selVo 查询条件
     * @return 符合条件的仓库新
     */
    public List<SysWarehouse> externalOrderAllData(SysWarehouseExternalOrderVo selVo) {
        LambdaQueryWrapper<SysWarehouse> queryWrapper = new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(Objects.nonNull(selVo.getWarehouseId()), SysWarehouse::getWarehouseId, selVo.getWarehouseId())
                .eq(SysWarehouse::getWarehouseStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(Objects.nonNull(selVo.getWarehouseType()), SysWarehouse::getWarehouseType, selVo.getWarehouseType())
                .in(CollUtil.isNotEmpty(selVo.getWarehouseTypeList()), SysWarehouse::getWarehouseType, selVo.getWarehouseTypeList());
        List<SysWarehouse> warehouseList = list(queryWrapper);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(warehouseList,
                SysWarehouse::getWarehouseId, SysWarehouse::setWarehouseName);
        return warehouseList;
    }

    /**
     * 初始化赠品/次品库数据
     *
     * @return 是否初始化成功
     */
    public BaseResult<Object> init() {
        List<Long> tenantIdList = sysTenantMapper.getAllTenantId();
        Map<Long, Long> orgMap = Maps.newHashMap();
        for (Long tenantId : tenantIdList) {
            List<SysOrganization> sysOrganizationList = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            if (CollUtil.isEmpty(sysOrganizationList)) {
                continue;
            }
            Map<Long, Long> orgIdMapTmp = sysOrganizationList.stream()
                    .collect(Collectors.toMap(SysOrganization::getOrgId, SysOrganization::getTenantId));
            orgMap.putAll(orgIdMapTmp);
        }

        if (CollUtil.isEmpty(orgMap)) {
            return BaseResult.ofSuccess();
        }

        List<Long> existsOrgIdList = baseMapper.selectExistsInitWarehouse();
        orgMap.entrySet().stream().filter(entry -> !existsOrgIdList.contains(entry.getKey()))
                .forEach(entry -> sysWarehouseCommonService.initFactoryDirectWarehouse(entry.getValue(), entry.getKey()));
        return BaseResult.ofSuccess();
    }

    /**
     * 仓库是否存在可用产品
     *
     * @param warehouseId 仓库id
     * @return 是否存在可用产品
     */
    public BaseResult<Boolean> availableProduct(Long warehouseId) {
        return BaseResult.ofSuccess(isAvailableProduct(Collections.singletonList(warehouseId)));
    }

    /**
     * 判断仓库是否存在库存商品
     *
     * @param idList 仓库id集合
     * @return 是否存在库存
     */
    private boolean isAvailableProduct(List<Long> idList) {
        return wmsWarehousePositionInventoryService.hasWarehouseInventory(idList);
    }

    public List<String> findByCodes(Long orgId) {
        return baseMapper.findByCodes(orgId);
    }


    /**
     * 查询组织工厂直发仓库信息
     *
     * @param orgId 组织id
     */
    public SysWarehouse getFactoryDirectWarehouse(Long orgId) {
        LambdaQueryWrapper<SysWarehouse> queryWrapper = new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, orgId)
                .eq(SysWarehouse::getWarehouseType, WarehouseTypeEnum.FACTORY_DIRECT.getCode())
                .eq(SysWarehouse::getWarehouseStatus, EnableDisableEnum.ENABLE.getValue());
        List<SysWarehouse> warehouses = list(queryWrapper);
        if (CollUtil.isNotEmpty(warehouses)) {
            return warehouses.get(0);
        }
        throw new ServiceException(AdminErrorCode.E16699);
    }

    /**
     * 查询组织启用的次品仓库信息。
     *
     * <p>每个组织初始化时有且仅有一个次品仓（不可删除、不可新增同类型仓库），
     * 这里按组织 + 仓库类型取第一条启用记录。与工厂直发仓不同，
     * 次品仓可能被停用，查不到时不抛错，返回 null 由调用方降级处理。</p>
     *
     * @param orgId 组织id
     * @return 启用的次品仓；组织下不存在或已全部停用时返回 null
     */
    public SysWarehouse getDefectiveWarehouse(Long orgId) {
        LambdaQueryWrapper<SysWarehouse> queryWrapper = new LambdaQueryWrapper<SysWarehouse>()
                .eq(SysWarehouse::getOrgId, orgId)
                .eq(SysWarehouse::getWarehouseType, WarehouseTypeEnum.DEFECTIVE.getValue())
                .eq(SysWarehouse::getWarehouseStatus, EnableDisableEnum.ENABLE.getValue());
        List<SysWarehouse> warehouses = list(queryWrapper);
        if (CollUtil.isEmpty(warehouses)) {
            return null;
        }
        return warehouses.get(0);
    }
}
