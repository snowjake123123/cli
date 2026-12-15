package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.api.dto.InventoryBalanceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryBalanceRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.StocktakeGuardEndReqDto;
import com.huake.erp.wms.api.dto.StocktakeGuardEndRespDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStartReqDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStartRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.SystemBatchTypeEnum;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.dao.WmsTakeStockBillMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.enums.WmsInventoryStatusEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsBatchDimensionResult;
import com.huake.erp.wms.util.WmsBatchDimensionValidator;
import com.huake.erp.wms.vo.req.WmsCheckPdDetailsReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckBillReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPdDetailsVo;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import com.huake.erp.wms.vo.resp.WmsProfitLossRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillPageVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillRespVo;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 库存盘点单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-05
 */
@Slf4j
@Service
public class WmsTakeStockBillService extends ServiceImpl<WmsTakeStockBillMapper, WmsInventoryCheckBillBase> {

    @Resource
    private SysCodeRuleBillService codeRuleService;
    @Resource
    private WmsTakeStockBillMapper billMapper;
    @Resource
    private WmsTakeStockCheckerService checkerService;
    @Resource
    private WmsTakeStockProductService productService;
    @Resource
    private WmsTakeStockResultService resultService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOtherInOrderService wmsOtherInOrderService;
    @Resource
    private WmsOtherOutOrderService wmsOtherOutOrderService;
    /**
     * 订单溯源服务
     */
    @Resource
    private WmsOrderTraceService orderTraceService;
    /**
     * 库存盘点单审核触发业务
     */
    @Resource
    private WmsTakeStockBillAutoService takeStockBillAutoService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    /**
     * 国际化消息源，用于按当前登录语言解析批次来源展示名称
     */
    @Resource
    private MessageSource messageSource;

    /**
     * 全盘与按商品盘点同口径判断该仓库是否处于盘点期间（生成盘点单即锁定，锁定至审批通过/终止/关闭）。
     *
     * @param warehouseId 仓库id
     */
    public void checkWarehouse(Long warehouseId) {
        Map<Long, String> guardedWarehouses = guardedWarehouseNames(CollUtil.toList(warehouseId));
        if (MapUtil.isNotEmpty(guardedWarehouses)) {
            throw new ServiceException(WmsErrorCode.E44425, joinWarehouseNames(guardedWarehouses));
        }
    }

    /**
     * 出库类单据提交前校验仓库是否处于盘点期间，命中抛出不可出库提示。
     *
     * @param warehouseId 出库仓库id
     */
    public void checkWarehouseForOutbound(Long warehouseId) {
        checkWarehousesForOutbound(CollUtil.toList(warehouseId));
    }

    /**
     * 出运计划提交前校验涉及 SKU 在被盘点仓库是否存在库存。
     *
     * <p>出运计划提交时尚无分配事实（货源为审批通过后自动推荐），无法按仓库精确拦截；
     * 口径为：组织内存在活动盘点（全盘与按商品盘点同口径）时，出运计划 SKU 在任一被盘仓库
     * 尚有现存库存即拦截，避免后续自动分配落在被盘仓库。无活动盘点时直接放行，不产生远程查询。 </p>
     *
     * @param skuPdIds 出运计划产品行的 SKU 集合
     */
    public void checkInvoiceStocktakeGuard(Collection<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return;
        }
        // 1. 先查组织内全部被盘仓库（生成即锁口径），无活动盘点时零远程开销直接放行
        Map<Long, String> guardedWarehouses = guardedWarehouseNames(null);
        if (MapUtil.isEmpty(guardedWarehouses)) {
            return;
        }
        // 2. 按 SKU × 被盘仓库组合查询现存余额，任一组合有货即命中拦截
        List<InventoryBalanceQueryItemDto> items = new ArrayList<>();
        for (Long skuPdId : skuPdIds) {
            if (skuPdId == null) {
                continue;
            }
            for (Long warehouseId : guardedWarehouses.keySet()) {
                InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
                item.setRequestKey(skuPdId + ":" + warehouseId);
                item.setSkuPdId(skuPdId);
                item.setWarehouseId(warehouseId);
                items.add(item);
            }
        }
        InventoryBalanceBatchQueryReqDto request = new InventoryBalanceBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        request.setItems(items);
        BaseResult<List<InventoryBalanceRespDto>> result = remoteWmsQueryService.balanceBatchQuery(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            return;
        }
        Map<Long, String> hitWarehouses = new HashMap<>();

        for (InventoryBalanceRespDto balance : result.getData()) {
            if (balance.getWarehouseId() != null && balance.getInventoryQty() != null
                    && balance.getInventoryQty().signum() > 0) {
                hitWarehouses.putIfAbsent(balance.getWarehouseId(),
                        guardedWarehouses.get(balance.getWarehouseId()));
            }
        }
        if (MapUtil.isNotEmpty(hitWarehouses)) {
            throw new ServiceException(WmsErrorCode.E44495, joinWarehouseNames(hitWarehouses));
        }
    }

    /**
     * 出库执行类单据提交前按仓库集合校验是否处于盘点期间，命中抛出不可出库提示。
     *
     * <p>拣配、出库通知等单据表头无仓库字段，仓库集合由 WMS 分配事实反查得出。 </p>
     *
     * @param warehouseIds 出库涉及的仓库id集合
     */
    public void checkWarehousesForOutbound(Collection<Long> warehouseIds) {
        Map<Long, String> guardedWarehouses = guardedWarehouseNames(warehouseIds);
        if (MapUtil.isNotEmpty(guardedWarehouses)) {
            throw new ServiceException(WmsErrorCode.E44495, joinWarehouseNames(guardedWarehouses));
        }
    }

    /**
     * 查询仓库集合中处于盘点期间的仓库（全盘与按商品盘点均整仓锁定）。
     *
     * @param warehouseIds 仓库id集合，null 时查询组织内全部被盘仓库
     * @return 被盘点仓库 ID 到仓库名称的映射，无命中时为空 Map
     */
    private Map<Long, String> guardedWarehouseNames(Collection<Long> warehouseIds) {
        if (CollUtil.isEmpty(warehouseIds) && warehouseIds != null) {
            return Map.of();
        }
        LambdaQueryWrapper<WmsInventoryCheckBillBase> wrapper = new LambdaQueryWrapper<WmsInventoryCheckBillBase>()
                .in(WmsInventoryCheckBillBase::getInventoryType,
                        NumberConstants.INTEGER_ONE, NumberConstants.INTEGER_TWO)
                .in(WmsInventoryCheckBillBase::getCheckState,
                        BizOrderStatusEnum.UN_COMPLETED.getValue(),
                        BizOrderStatusEnum.EXECUTE.getValue())
                .eq(WmsInventoryCheckBillBase::getOrgId, SecurityUtil.getUser().getOrgId());
        if (warehouseIds != null) {
            wrapper.in(WmsInventoryCheckBillBase::getWarehouseId, warehouseIds);
        }
        List<WmsInventoryCheckBillBase> billBases = list(wrapper);
        Map<Long, String> guardedWarehouses = new HashMap<>();
        for (WmsInventoryCheckBillBase billBase : billBases) {
            // 同一仓库可能同时存在全盘与按商品盘点未完结单据，仓库名取首个即可
            guardedWarehouses.putIfAbsent(billBase.getWarehouseId(), billBase.getWarehouseName());
        }
        return guardedWarehouses;
    }

    /**
     * 拼接被盘点仓库名称列表，仓库名为空时回退仓库 ID。
     *
     * @param guardedWarehouses 被盘点仓库映射
     * @return 逗号分隔的仓库名称
     */
    private String joinWarehouseNames(Map<Long, String> guardedWarehouses) {
        String names = guardedWarehouses.values().stream()
                .filter(Objects::nonNull).collect(Collectors.joining(StrPool.COMMA));
        if (StrUtil.isNotBlank(names)) {
            return names;
        }
        return guardedWarehouses.keySet().stream().map(String::valueOf)
                .collect(Collectors.joining(StrPool.COMMA));
    }

    /**
     * 生成盘点单
     *
     * @param checkBillBase 盘点单data
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> generate(WmsInventoryCheckBillBase checkBillBase) {
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.GENERATE_FAILED);
        }
        checkBillBase.setIsFinish(WmsInventoryStatusEnum.NEVER_START_INVENTORY.getVal());
        checkBillBase.setCheckId(IdWorker.getId());
        SecurityUserInfo user = SecurityUtil.getUser();
        checkBillBase.setCheckCode(codeRuleService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVENTORY_CHECK_SHEET,
                        BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET, checkBillBase.getCheckId(),
                        checkBillBase.getCheckCode(), user.getOrgId(), user.getTenantId())));
        checkBillBase.setCheckState(BizOrderStatusEnum.UN_COMPLETED.getValue());
        checkBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        save(checkBillBase);
        // 订单溯源
        orderTraceService.insert(BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET,
                checkBillBase.getCheckId(), checkBillBase.getCheckCode(), checkBillBase.getSourceOrderId());
        // 生成即建立 WMS 盘点保护（与 ERP 提交拦截"生成即锁"窗口对齐）：库存页盘点数量随生成展示、
        // WMS 动作门禁同步生效。放在方法末位压缩远程调用后本地回滚导致保护悬挂的窗口；
        // 开始盘点入口复用空阶段 operationId，WMS 发现已存在同单保护时幂等返回（restarted）。
        // 同仓库已有其他活动盘点保护时此处按 51014 拒绝生成，与"生成即锁"语义一致。
        startStocktakeGuard(checkBillBase, "_G");

        return BaseResult.ofSuccess();
    }

    /**
     * 库存盘点单列表（分页）
     *
     * @param reqVo 查询参数实体类
     * @return 盘点单列表
     */
    public BaseResult<Page<WmsInventoryCheckBillPageVo>> findList(WmsInventoryCheckBillReqVo reqVo) {
        Page<WmsInventoryCheckBillPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<WmsInventoryCheckBillPageVo> iPage = billMapper.findList(page, reqVo);

        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 库存盘点单详情
     *
     * @param id 盘点单id
     * @return 盘点单详情
     */
    public BaseResult<WmsInventoryCheckBillRespVo> findById(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        // 单据属于其它组织时按无数据处理
        if (ObjectUtil.isNull(checkBillBase) || ObjectUtil.isNull(checkBillBase.getSourceOrderId())
                || !Objects.equals(checkBillBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }

        WmsInventoryCheckBillRespVo response = getWmsInventoryCheckBillRespVo(checkBillBase);
        return BaseResult.ofSuccess(response);
    }

    /**
     * 构建详情响应对象
     *
     * @param checkBillBase 盘点单基础信息
     * @return 盘点单详情对象
     */
    private WmsInventoryCheckBillRespVo getWmsInventoryCheckBillRespVo(WmsInventoryCheckBillBase checkBillBase) {
        // 盘点人信息
        List<WmsInventoryCheckerRelation> checkerList = checkerService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                        .eq(WmsInventoryCheckerRelation::getPlanId, checkBillBase.getSourceOrderId()));
        // 盘点产品信息
        List<WmsInventoryCheckProduct> checkProducts = productService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                        .eq(WmsInventoryCheckProduct::getPlanId, checkBillBase.getSourceOrderId()));
        Boolean inventoryBookVolumeCanBeViewed = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.INVENTORY_BOOK_VOLUME_CAN_BE_VIEWED, SecurityUtil.getUser().getOrgId());
        if (Boolean.FALSE.equals(inventoryBookVolumeCanBeViewed) && checkBillBase.getIsFinish() != 2) {
            checkProducts.forEach(product -> product.setBookVolume(null));
        }
        if (Boolean.TRUE.equals(inventoryBookVolumeCanBeViewed) && checkBillBase.getCheckState() == 1 && checkBillBase.getIsFinish() == 0) {
            // 盘点未开始或未结束时按计划 SKU 批量读取 WMS 当前仓库账面总量回显
            Map<Long, BigDecimal> skuBookVolumeMap = queryBookVolumeMap(checkBillBase.getWarehouseId(), checkProducts);
            checkProducts.forEach(product -> product.setBookVolume(
                    skuBookVolumeMap.getOrDefault(product.getSkuPdId(), BigDecimal.ZERO)));
        }
        // 批量设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(checkProducts, WmsInventoryCheckProduct::getPdId, "pdMainPath");
        // 构建响应对象
        WmsInventoryCheckBillRespVo response = new WmsInventoryCheckBillRespVo();
        response.setCheckBillBase(checkBillBase);
        response.setCheckerInfos(checkerList);
        response.setProductInfos(checkProducts);
        return response;
    }

    /**
     * 根据仓库id和产品id查询该仓库下对应仓位的产品信息
     *
     * @param reqVo 查询参数
     * @return 对应仓位的产品信息
     */
    public BaseResult<List<WmsInventoryCheckPdDetails>> checkPdDetails(WmsCheckPdDetailsReqVo reqVo) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(reqVo.getCheckId());
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验该盘点单是否已开始盘点
        String key = RedisLockKeyEnum.TAKE_STOCK_BILL
                .getRealKey(user.getOrgId(), reqVo.getCheckId());
        if (RedisUtil.strExistKey(key)) {
            // 单据存在锁，已开始盘点
            String detailsKey = RedisLockKeyEnum.TAKE_STOCK_PRODUCT.getRealKey(reqVo.getCheckId(), reqVo.getId());
            // 校验详情按钮锁是否存在
            if (RedisUtil.hasKey(detailsKey)) {
                Map<String, String> detailsVal = RedisUtil.hashGet(detailsKey);
                if (!detailsVal.containsKey(user.getUserId().toString())) {
                    return BaseResult.ofFailWithArgs(WmsErrorCode.CURRENT_PRODUCT_IS_BEING_INVENTORIED, detailsVal.values());
                }
            } else {
                Map<String, String> lockMap = Map.of(user.getUserId().toString(), user.getRealName());
                if (!RedisUtil.hashSet(detailsKey, lockMap)) {
                    return BaseResult.ofFail(WmsErrorCode.LOCKING_FAILURE);
                }
            }
        }
        // 查询是否有盘点历史记录
        List<WmsInventoryCheckPdDetails> pdDetails = getWmsInventoryCheckPdDetailsPage(reqVo, checkBillBase);
        if (Boolean.FALSE.equals(reqVo.getInventoryBookVolumeCanBeViewed())) {
            pdDetails.forEach(p -> p.setBookAmount(null));
        }
        // 外部批次键与生产、失效日期是后端批次对齐用的技术快照，不向前端展示
        pdDetails.forEach(p -> {
            p.setExternalBatchKey(null);
            p.setProductionDate(null);
            p.setExpiryDate(null);
        });
        if (batchSwitchService.enabled()) {
            // 批次来源名称按当前登录语言由类型编码重新翻译，落库快照语言可能与查看语言不一致
            resolveBatchSourceNames(pdDetails);
        } else {
            // 未启用批次管理时批次展示字段置空返回；WMS 不读取该参数，返回行可能仍带批次值，只影响展示、不覆盖落库快照
            pdDetails.forEach(p -> {
                p.setSystemBatchNo(null);
                p.setExternalBatchNo(null);
                p.setExternalBatchKey(null);
                p.setBatchSource(null);
                p.setBatchSourceType(null);
            });
        }
        return BaseResult.ofSuccess(pdDetails);
    }

    /**
     * 按批次来源类型编码重新解析批次来源名称，保证前端展示文案跟随当前登录语言。
     * <p>落库的批次来源名称是懒生成时 WMS 按当时语言返回的快照，切换语言后快照不再匹配，
     * 因此展示统一以类型编码为准重新翻译；类型编码缺失的历史行保留原快照名称兜底。
     *
     * @param pdDetails 盘点结果明细集合
     */
    private void resolveBatchSourceNames(List<WmsInventoryCheckPdDetails> pdDetails) {
        Locale locale = UserLocaleContextHolder.getLocale();
        for (WmsInventoryCheckPdDetails detail : pdDetails) {
            SystemBatchTypeEnum batchSource = SystemBatchTypeEnum.fromCode(detail.getBatchSourceType());
            if (batchSource != null) {
                detail.setBatchSource(messageSource.getMessage(
                        batchSource.getI18nKey(), null, batchSource.getDescription(), locale));
            }
        }
    }

    /**
     * 如果有盘点记录则获取盘点结果记录，如果没有则获取该仓库下该产品每个仓位信息
     * <p>补批次规则：开启批次管理且本地明细不存在系统批次行时才从 WMS 按仓位+批次补；
     * 仅存在非零账面历史无批次明细时先删除旧行再补；零账面无批次行保留实盘结果，
     * 未开启批次管理时按仓位聚合落库、不写批次字段。
     * <p>降批次规则：批次开启时生成的批次行在参数关闭后，打开明细即按仓位聚合重建快照
     * （已录实盘求和保留），保证展示合并行且后续保存实盘、提交校验同口径，而非仅展示层隐藏批次。
     *
     * @param reqVo 请求参数
     * @param checkBillBase 库内盘点单，已结束时只读取原明细
     * @return 盘点结果记录
     */
    private List<WmsInventoryCheckPdDetails> getWmsInventoryCheckPdDetailsPage(
            WmsCheckPdDetailsReqVo reqVo, WmsInventoryCheckBillBase checkBillBase) {
        Boolean inventoryBookVolumeCanBeViewed = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.INVENTORY_BOOK_VOLUME_CAN_BE_VIEWED, SecurityUtil.getUser().getOrgId());
        reqVo.setInventoryBookVolumeCanBeViewed(inventoryBookVolumeCanBeViewed);
        List<WmsInventoryCheckPdDetails> pdDetails = resultService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                        .eq(WmsInventoryCheckPdDetails::getCheckProductId, reqVo.getId()));
        // 结束盘点后切换批次只影响展示，不能通过查看明细重建快照、覆盖已盘结果。
        if (WmsInventoryStatusEnum.END_INVENTORY.getVal().equals(checkBillBase.getIsFinish())) {
            return pdDetails;
        }
        boolean batchEnabled = batchSwitchService.enabled();
        // 按系统批次判断是否已补过批次：存在 systemBatchNo 非空的行即视为已补，不再补充
        boolean hasBatchRows = pdDetails.stream().anyMatch(d -> StrUtil.isNotBlank(d.getSystemBatchNo()));
        // 批次开启时生成的批次行在参数关闭后仍是拆分行，展示层清批次会出现多行空白批次列；
        // 与懒生成对齐直接重建落库：按仓位聚合（已录实盘求和保留），后续保存实盘、提交校验都工作在合并行上
        if (!batchEnabled && hasBatchRows) {
            List<WmsInventoryCheckPdDetails> mergedDetails = mergeRowsByPositionWithResult(pdDetails);
            resultService.remove(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                    .eq(WmsInventoryCheckPdDetails::getCheckProductId, reqVo.getId()));
            resultService.batchInsert(reqVo.getId(), mergedDetails);
            log.info("盘点明细按关模式聚合重建：checkId={}, checkProductId={}, 原批次行数={}, 聚合行数={}",
                    checkBillBase.getCheckId(), reqVo.getId(), pdDetails.size(), mergedDetails.size());
            return mergedDetails;
        }
        // 零账面行没有可继承批次，保留已录入实盘数量，不能每次打开都删除重建。
        boolean needsBatchRows = batchEnabled && !hasBatchRows && pdDetails.stream()
                .anyMatch(detail -> detail.getBookAmount() == null || detail.getBookAmount().signum() != 0);
        if (CollUtil.isEmpty(pdDetails) || needsBatchRows) {
            if (batchEnabled && CollUtil.isNotEmpty(pdDetails)) {
                // 开启批次且仅有历史无批次明细：先删除该 SKU 无系统批次的旧行，避免与新增批次行并存
                resultService.remove(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                        .eq(WmsInventoryCheckPdDetails::getCheckProductId, reqVo.getId())
                        .and(w -> w.isNull(WmsInventoryCheckPdDetails::getSystemBatchNo)
                                .or().eq(WmsInventoryCheckPdDetails::getSystemBatchNo, "")));
            }
            pdDetails = productService.checkPdDetails(reqVo);
            // 未启用批次管理时按仓位聚合落库，不按批次拆行、不写批次字段
            if (!batchEnabled) {
                pdDetails = mergeByPosition(pdDetails);
            }
            resultService.batchInsert(reqVo.getId(), pdDetails);
        }
        return pdDetails;
    }

    /**
     * 未启用批次管理时，把 WMS 仓位+批次行按仓位聚合为一行（账面数量求和、批次字段留空）
     *
     * @param rows WMS 仓位批次行
     * @return 按仓位聚合后的明细行
     */
    private List<WmsInventoryCheckPdDetails> mergeByPosition(List<WmsInventoryCheckPdDetails> rows) {
        Map<Long, WmsInventoryCheckPdDetails> merged = new LinkedHashMap<>();
        for (WmsInventoryCheckPdDetails row : rows) {
            WmsInventoryCheckPdDetails target = merged.get(row.getPositionId());
            if (target == null) {
                WmsInventoryCheckPdDetails copy = new WmsInventoryCheckPdDetails();
                copy.setPositionId(row.getPositionId());
                copy.setPositionCode(row.getPositionCode());
                copy.setBookAmount(row.getBookAmount());
                merged.put(row.getPositionId(), copy);
            } else {
                target.setBookAmount(target.getBookAmount() == null ? row.getBookAmount()
                        : target.getBookAmount().add(row.getBookAmount()));
            }
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * 开始盘点（锁定出入库单和调拨单的提交）
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsInventoryCheckBillRespVo> startCount(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(checkBillBase.getCheckState())) {
            return BaseResult.ofFail(WmsErrorCode.CANCELLED_BILL_CANNOT_COUNTED);
        }
        verifyCheckAuth(checkBillBase);
        // 判断是否有锁，没有则上锁
        String key = RedisLockKeyEnum.TAKE_STOCK_BILL.getRealKey(SecurityUtil.getUser().getOrgId(), id);
        if (!RedisUtil.strExistKey(key)) {
            RedisUtil.strSet(key, checkBillBase.getWarehouseId());
        }
        takeStockStatusHandle(id, checkBillBase);
        // 审核驳回订单状态变更为未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(checkBillBase.getFlowState())) {
            BaseResult<Object> disable = processOperation.disable(id);
            if (!disable.isSuccess()) {
                return BaseResult.ofFail(disable.getCode(), disable.getMsg(), null);
            }
            checkBillBase.setCheckState(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        bookVolumeUpdate(checkBillBase);
        // 派发 WMS 盘点保护，保护成功后才返回可录入详情；原 ERP 仓库锁由盘点保护替代。
        // 首次开始使用空阶段标识，网络重试复用同一 operationId 幂等回放
        startStocktakeGuard(checkBillBase, "");
        WmsInventoryCheckBillRespVo response = getWmsInventoryCheckBillRespVo(checkBillBase);
        return BaseResult.ofSuccess(response);
    }

    /**
     * 派发开始盘点保护（STOCKTAKE_GUARD_START）
     *
     * @param checkBillBase 盘点单
     * @param phase         保护阶段标识：首次开始与重新开始区分，避免固定 operationId 被首次成功结果占用后
     *                      重新开始无法重建保护（close 已结束保护，同一 operationId 会幂等回放首次结果）
     */
    private void startStocktakeGuard(WmsInventoryCheckBillBase checkBillBase, String phase) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WarehouseOperationReqDto<StocktakeGuardStartReqDto> request = new WarehouseOperationReqDto<>();
        // 开始盘点保护以盘点单+阶段为唯一业务身份，固定复用同一 operationId；
        // WMS 幂等执行器按 operationId 回放首次结果，网络重试或重复点击不会生成新请求撞业务动作唯一键。
        // effectiveAt 使用单据创建时间保持稳定，保证相同 operationId 的请求摘要一致可被幂等回放
        request.setOperationId("STOCKTAKE_START_" + checkBillBase.getCheckId() + phase);
        request.setOrgId(simpleUser.getOrgId());
        request.setEffectiveAt(checkBillBase.getCreateTime() == null
                ? LocalDateTime.now() : checkBillBase.getCreateTime().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDateTime());
        StocktakeGuardStartReqDto data = new StocktakeGuardStartReqDto();
        data.setStocktakeBillId(checkBillBase.getCheckId());
        data.setStocktakeBillCode(checkBillBase.getCheckCode());
        data.setStocktakeBillCreatorId(checkBillBase.getCreateBy());
        data.setWarehouseId(checkBillBase.getWarehouseId());
        data.setStartReasonCode(NumberConstants.INTEGER_ONE);
        request.setData(data);
        BaseResult<StocktakeGuardStartRespDto> result = remoteWmsOperateService.startStocktakeGuard(request);
        if (result == null || !result.isSuccess()) {
            throw new ServiceException(result == null ? WmsErrorCode.E44465 : result.errorCode());
        }
        // 保护状态 0 表示保护中，保护未建立视为失败
        StocktakeGuardStartRespDto resp = result.getData();
        if (resp == null || !NumberConstants.INTEGER_ZERO.equals(resp.getGuardStatus())) {
            throw new ServiceException(WmsErrorCode.E44465);
        }
    }

    /**
     * 派发结束盘点保护（STOCKTAKE_GUARD_END）
     *
     * @param checkBillBase 盘点单
     * @param endReasonCode 结束原因：1 审核通过 2 终止盘点
     */
    public void endStocktakeGuard(WmsInventoryCheckBillBase checkBillBase, Integer endReasonCode) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WarehouseOperationReqDto<StocktakeGuardEndReqDto> request = new WarehouseOperationReqDto<>();
        // 结束盘点保护按盘点单+结束原因组合固定 operationId：同一结束场景（close/审核通过/终止）幂等回放，
        // 不同结束原因（endReasonCode 不同）请求摘要不同，需用不同 operationId 避免摘要冲突。
        // effectiveAt 使用单据创建时间保持稳定，保证相同 operationId 的请求摘要一致可被幂等回放
        request.setOperationId("STOCKTAKE_END_" + checkBillBase.getCheckId() + "_" + endReasonCode);
        request.setOrgId(simpleUser.getOrgId());
        request.setEffectiveAt(checkBillBase.getCreateTime() == null
                ? LocalDateTime.now() : checkBillBase.getCreateTime().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDateTime());
        StocktakeGuardEndReqDto data = new StocktakeGuardEndReqDto();
        data.setStocktakeBillId(checkBillBase.getCheckId());
        data.setStocktakeBillCode(checkBillBase.getCheckCode());
        data.setStocktakeBillCreatorId(checkBillBase.getCreateBy());
        data.setWarehouseId(checkBillBase.getWarehouseId());
        data.setEndReasonCode(endReasonCode);
        request.setData(data);
        BaseResult<StocktakeGuardEndRespDto> result = remoteWmsOperateService.endStocktakeGuard(request);
        if (result == null || !result.isSuccess()) {
            throw new ServiceException(result == null ? WmsErrorCode.E44465 : result.errorCode());
        }
    }

    private void takeStockStatusHandle(Long id, WmsInventoryCheckBillBase checkBillBase) {
        if (WmsInventoryStatusEnum.NEVER_START_INVENTORY.getVal().equals(checkBillBase.getIsFinish())) {
            update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                    .eq(WmsInventoryCheckBillBase::getCheckId, id)
                    .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                    .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                    .set(WmsInventoryCheckBillBase::getIsFinish, WmsInventoryStatusEnum.RESTART_INVENTORY.getVal()));
            checkBillBase.setIsFinish(WmsInventoryStatusEnum.RESTART_INVENTORY.getVal());
        }
    }

    /**
     * 保存盘点结果详情
     *
     * @param detailsVo 详情参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> takeStockDetails(WmsInventoryCheckPdDetailsVo detailsVo) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(detailsVo.getCheckId());
        if (WmsInventoryStatusEnum.END_INVENTORY.getVal().equals(checkBillBase.getIsFinish())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_ORDER_CANNOT_EDIT);
        }
        if (ObjectUtil.isNull(detailsVo) || CollUtil.isEmpty(detailsVo.getCheckPdDetails())) {
            return BaseResult.ofFail(WmsErrorCode.TAKE_STOCK_PD_DETAILS_CANNOT_NULL);
        }
        // 实盘数量须大于等于 0，否则拒绝保存；空值由 Controller 边界校验拦截
        for (WmsInventoryCheckPdDetails detail : detailsVo.getCheckPdDetails()) {
            if (detail.getCheckAmount().compareTo(BigDecimal.ZERO) < 0) {
                return BaseResult.ofFail(WmsErrorCode.CHECK_AMOUNT_ILLEGAL);
            }
        }
        try {
            resultService.batchEdit(detailsVo.getId(), detailsVo.getCheckPdDetails());
            // 关模式保存时同步清理库内旧批次，避免页面隐藏但旧值仍被提交校验误认。
            normalizeDetailsForBatchSwitch(checkBillBase, detailsVo.getId());
        } catch (Exception e) {
            log.error("Failed to add product inventory result details in batches -> {}", e);
            throw new ServiceException(WmsErrorCode.TAKE_STOCK_PD_DETAILS_INSERT_FAIL, e);
        } finally {
            String key = RedisLockKeyEnum.TAKE_STOCK_PRODUCT
                    .getRealKey(detailsVo.getCheckId(), detailsVo.getId());
            RedisUtil.delete(key);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 盘点单提交
     *
     * @param checkBillBase 盘点单基础信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(WmsInventoryCheckBillBase checkBillBase) {
        if (checkBillBase == null || !JHLongUtil.isNotNullOrZero(checkBillBase.getCheckId())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        Long instanceId = checkBillBase.getInstanceId();
        checkBillBase = billMapper.selectById(checkBillBase.getCheckId());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (checkBillBase == null || !Objects.equals(checkBillBase.getOrgId(), simpleUser.getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        // 计划、仓库及制单信息以库内单据为准，仅保留本次选择的审批流程。
        checkBillBase.setInstanceId(instanceId);
        log.info("盘点单提交开始：checkId={}, checkCode={}", checkBillBase.getCheckId(), checkBillBase.getCheckCode());
        verifyCheckAuth(checkBillBase);
        // 1. 批次参数中途由开启切为关闭后，库内明细快照仍带批次行，提交前按仓位聚合归一化，避免口径不一致卡死提交
        normalizeDetailsForBatchSwitch(checkBillBase, null);
        // 2. 复用盘点明细校验批次及盘亏库存，全部通过后才变更状态、启动审批。
        validateSubmitDetails(checkBillBase);
        update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                .set(WmsInventoryCheckBillBase::getCheckState, BizOrderStatusEnum.EXECUTE.getValue())
                .set(WmsInventoryCheckBillBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .set(WmsInventoryCheckBillBase::getInstanceId, checkBillBase.getInstanceId())
                .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                .eq(WmsInventoryCheckBillBase::getCheckId, checkBillBase.getCheckId()));
        processOperation.createProcess(getPcsSubmitParam(checkBillBase))
                // 审核通过后的状态更新、结束 WMS 盘点保护和盈亏处理由 approve 固定串行编排。
                // 结束保护仅发生在审核通过的已完成状态路径，closeCount 只结束盘点录入阶段。
                .addTrigger(PcsHiTriggerEnum.AGREE, takeStockBillAutoService::approve)
                .addTrigger(PcsHiTriggerEnum.REJECT, takeStockBillAutoService::approveReject)
                .setStateColumn(WmsInventoryCheckBillBase::getFlowState)
                .start();
        log.info("盘点单提交完成：checkId={}, checkCode={}", checkBillBase.getCheckId(), checkBillBase.getCheckCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 终止盘点（释放锁）
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> endCount(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        // 校验当前登陆人是否为盘点人
        verifyCheckAuth(checkBillBase);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 释放锁
        String key = RedisLockKeyEnum.TAKE_STOCK_BILL.getRealKey(user.getOrgId(), id);
        if (Boolean.TRUE.equals(RedisUtil.strExistKey(key))) {
            Boolean isSuccess = RedisUtil.delete(key);
            if (Boolean.FALSE.equals(isSuccess)) {
                return BaseResult.ofFail(WmsErrorCode.END_INVENTORY_LOCK_RELEASE_FAILURE);
            }
        }
        // 派发结束盘点保护（终止盘点原因 2），成功后更新单据状态；原 ERP 仓库锁不再使用
        endStocktakeGuard(checkBillBase, NumberConstants.INTEGER_TWO);
        // 修改单据状态为已作废
        update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                .eq(WmsInventoryCheckBillBase::getCheckId, id)
                .set(WmsInventoryCheckBillBase::getUpdateBy, user.getUserId())
                .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                .set(WmsInventoryCheckBillBase::getCheckState, BizOrderStatusEnum.CANCELLED.getValue()));
        return BaseResult.ofSuccess();
    }

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id     计划单id
     * @param pageVO 分页参数
     * @return 产品列表
     */
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByPlanId(Long id, PageVO pageVO) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        Page<WmsCheckProductPageRespVo> iPage = productService.findPdsByPlanId(checkBillBase.getSourceOrderId(), pageVO);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 结束盘点
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> closeCount(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        // 结束录入前固化关模式快照，防止保存后切换参数留下隐藏批次。
        normalizeDetailsForBatchSwitch(checkBillBase, null);
        // 结束盘点仅结束录入阶段，不能据此释放仓库保护；单据仍为未完成/执行中时必须继续锁定。
        // 审核通过将 check_state 更新为已完成后，才由 approve 统一结束 WMS 盘点保护。
        update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                .eq(WmsInventoryCheckBillBase::getCheckId, id)
                .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                .set(WmsInventoryCheckBillBase::getIsFinish, WmsInventoryStatusEnum.END_INVENTORY.getVal()));
        return BaseResult.ofSuccess();
    }

    /**
     * 释放产品信息详情按钮锁
     *
     * @param reqVo 产品信息id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> unLockPdDetails(WmsCheckPdDetailsReqVo reqVo) {
        String key = RedisLockKeyEnum.TAKE_STOCK_PRODUCT.getRealKey(reqVo.getCheckId(), reqVo.getId());
        if (Boolean.TRUE.equals(RedisUtil.hasKey(key)) && (Boolean.FALSE.equals(RedisUtil.delete(key)))) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_DETAILS_LOCK_RELEASE_FAILURE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 重新开始盘点
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> restartCount(Long id) {
        WmsInventoryCheckBillBase checkBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)
                || BizOrderStatusEnum.CANCELLED.getValue().equals(checkBillBase.getCheckState())) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_BILL_CANNOT_RESTART);
        }
        verifyCheckAuth(checkBillBase);
        // 结束盘点已释放保护，重新开始需重建 WMS 盘点保护，保证重录期间账面与出入库一致；
        // 使用重新开始阶段标识，避免复用首次成功的 operationId 被幂等回放而无法重建保护
        startStocktakeGuard(checkBillBase, "_R");
        update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                .eq(WmsInventoryCheckBillBase::getCheckId, id)
                .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                .set(WmsInventoryCheckBillBase::getIsFinish, WmsInventoryStatusEnum.RESTART_INVENTORY.getVal()));
        bookVolumeUpdate(checkBillBase);
        return BaseResult.ofSuccess();
    }

    private void bookVolumeUpdate(WmsInventoryCheckBillBase checkBillBase) {
        List<WmsInventoryCheckProduct> checkProducts = productService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                        .eq(WmsInventoryCheckProduct::getPlanId, checkBillBase.getSourceOrderId()));
        // 按计划 SKU 批量读取 WMS 当前仓库账面总量，回填产品汇总账面数量
        Map<Long, BigDecimal> skuBookVolumeMap = queryBookVolumeMap(checkBillBase.getWarehouseId(), checkProducts);
        checkProducts.forEach(product -> {
            BigDecimal bookVolume = skuBookVolumeMap.getOrDefault(product.getSkuPdId(), BigDecimal.ZERO);
            productService.update(new LambdaUpdateWrapper<WmsInventoryCheckProduct>()
                    .eq(WmsInventoryCheckProduct::getId, product.getId())
                    .set(WmsInventoryCheckProduct::getBookVolume, bookVolume));
        });
    }

    /**
     * 按计划 SKU 批量调用 balanceBatchQuery 读取当前仓库账面总量
     *
     * @param warehouseId 盘点仓库id
     * @param products    计划产品
     * @return skuPdId -> 账面总量
     */
    private Map<Long, BigDecimal> queryBookVolumeMap(Long warehouseId, List<WmsInventoryCheckProduct> products) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Integer warehouseType = sysWarehouseService.getById(warehouseId).getWarehouseType();
        InventoryBalanceBatchQueryReqDto request = new InventoryBalanceBatchQueryReqDto();
        request.setOrgId(simpleUser.getOrgId());
        List<InventoryBalanceQueryItemDto> items = new ArrayList<>(products.size());
        for (WmsInventoryCheckProduct product : products) {
            InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
            item.setRequestKey(String.valueOf(product.getSkuPdId()));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setWarehouseType(warehouseType);
            item.setWarehouseId(warehouseId);
            items.add(item);
        }
        request.setItems(items);
        BaseResult<List<InventoryBalanceRespDto>> result = remoteWmsQueryService.balanceBatchQuery(request);
        if (result == null || !result.isSuccess()) {
            throw new ServiceException(result == null ? WmsErrorCode.E44426 : result.errorCode());
        }
        Map<Long, BigDecimal> bookVolumeMap = new HashMap<>(items.size());
        for (InventoryBalanceRespDto row : result.getData()) {
            bookVolumeMap.put(row.getSkuPdId(), row.getInventoryQty() == null ? BigDecimal.ZERO : row.getInventoryQty());
        }
        return bookVolumeMap;
    }

    /**
     * 批次参数中途切换的明细快照归一化。
     * <p>盘点明细是懒生成落库的快照：批次参数开启时从 WMS 按仓位+批次生成，关闭时按仓位聚合落库。
     * 参数由开启切为关闭后，已落库的批次行不会被懒生成重写（重生成只覆盖"开启且无批次行"方向），
     * 展示层清批次只影响显示不覆盖快照，提交时批次维度校验将始终失败（44021）且无法通过刷新页面自愈。
     * 本方法在保存实盘、结束录入和提交前按当前参数归一化：未启用批次管理且明细存在批次行时按仓位聚合重建
     * （账面、实盘求和，批次字段清空），数据形态与关模式新生成单据完全一致；
     * 存在漏盘（实盘为空）的产品跳过归一化，由 validateSubmitDetails 按原口径拦截，避免合并掩盖漏盘。
     *
     * @param checkBillBase 盘点单
     * @param checkProductId 保存时限定当前商品，结束录入和提交时为空以校验整单
     */
    private void normalizeDetailsForBatchSwitch(WmsInventoryCheckBillBase checkBillBase, Long checkProductId) {
        // 1. 参数开启时明细本就应带批次，无需归一化
        if (batchSwitchService.enabled()) {
            return;
        }
        List<WmsInventoryCheckProduct> products = productService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                        .eq(WmsInventoryCheckProduct::getPlanId, checkBillBase.getSourceOrderId())
                        .eq(JHLongUtil.isNotNullOrZero(checkProductId), WmsInventoryCheckProduct::getId, checkProductId));
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(WmsInventoryCheckProduct::getId).collect(Collectors.toList());
        Map<Long, List<WmsInventoryCheckPdDetails>> detailMap = resultService.list(
                        new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                                .in(WmsInventoryCheckPdDetails::getCheckProductId, productIds))
                .stream().collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        for (WmsInventoryCheckProduct product : products) {
            List<WmsInventoryCheckPdDetails> productDetails = detailMap.get(product.getId());
            // 2. 仅归一化存在批次行且无漏盘的产品；漏盘产品留给提交校验按原口径报错
            if (CollUtil.isEmpty(productDetails)
                    || productDetails.stream().noneMatch(d -> StrUtil.isNotBlank(d.getSystemBatchNo()))
                    || productDetails.stream().anyMatch(d -> d.getCheckAmount() == null)) {
                continue;
            }
            List<WmsInventoryCheckPdDetails> mergedDetails = mergeRowsByPositionWithResult(productDetails);
            // 3. 删旧批次行重建仓位行，再复用保存实盘的口径重算行级盈亏并反写产品级合计
            resultService.remove(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                    .eq(WmsInventoryCheckPdDetails::getCheckProductId, product.getId()));
            resultService.batchInsert(product.getId(), mergedDetails);
            resultService.batchEdit(product.getId(), mergedDetails);
            log.info("盘点单提交批次归一化：checkId={}, productId={}, 原批次行数={}, 聚合仓位行数={}",
                    checkBillBase.getCheckId(), product.getId(), productDetails.size(), mergedDetails.size());
        }
    }

    /**
     * 按仓位聚合已录入实盘的明细行：账面、实盘数量求和，批次相关字段清空，非空备注拼接保留。
     * <p>与懒生成关模式聚合的 mergeByPosition（行尚无实盘）区分，本方法服务于实盘已录入后的归一化。
     *
     * @param rows 同一产品下的批次明细行
     * @return 按仓位聚合后的明细行
     */
    private List<WmsInventoryCheckPdDetails> mergeRowsByPositionWithResult(List<WmsInventoryCheckPdDetails> rows) {
        Map<Long, WmsInventoryCheckPdDetails> merged = new LinkedHashMap<>();
        for (WmsInventoryCheckPdDetails row : rows) {
            WmsInventoryCheckPdDetails target = merged.get(row.getPositionId());
            if (target == null) {
                WmsInventoryCheckPdDetails copy = new WmsInventoryCheckPdDetails();
                copy.setPositionId(row.getPositionId());
                copy.setPositionCode(row.getPositionCode());
                copy.setBookAmount(row.getBookAmount());
                copy.setCheckAmount(row.getCheckAmount());
                copy.setRemark(row.getRemark());
                merged.put(row.getPositionId(), copy);
                continue;
            }
            target.setBookAmount(addNullSafe(target.getBookAmount(), row.getBookAmount()));
            target.setCheckAmount(addNullSafe(target.getCheckAmount(), row.getCheckAmount()));
            // 备注非空且尚未包含时拼接保留，避免聚合丢失已录入的行级说明
            if (StrUtil.isNotBlank(row.getRemark())
                    && (StrUtil.isBlank(target.getRemark()) || !target.getRemark().contains(row.getRemark()))) {
                target.setRemark(StrUtil.isBlank(target.getRemark())
                        ? row.getRemark() : target.getRemark() + "；" + row.getRemark());
            }
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * 两个可空 BigDecimal 求和：单侧为空取另一侧，双空返回 null
     *
     * @param a 加数一
     * @param b 加数二
     * @return 求和结果
     */
    private BigDecimal addNullSafe(BigDecimal a, BigDecimal b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.add(b);
    }

    /**
     * 校验盘点明细完整性、批次维度及盘亏所需可用库存。
     *
     * @param checkBillBase 盘点单
     */
    private void validateSubmitDetails(WmsInventoryCheckBillBase checkBillBase) {
        List<WmsInventoryCheckProduct> products = productService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckProduct>()
                        .eq(WmsInventoryCheckProduct::getPlanId, checkBillBase.getSourceOrderId()));
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.TAKE_STOCK_DETAIL_MISSING);
        }
        List<Long> productIds = products.stream().map(WmsInventoryCheckProduct::getId).collect(Collectors.toList());
        List<WmsInventoryCheckPdDetails> details = resultService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                        .in(WmsInventoryCheckPdDetails::getCheckProductId, productIds));
        if (details.isEmpty()) {
            throw new ServiceException(WmsErrorCode.TAKE_STOCK_DETAIL_MISSING);
        }
        Map<Long, List<WmsInventoryCheckPdDetails>> detailMap = details.stream()
                .collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        // 每个计划产品都必须存在仓位批次明细且实盘数量非空，否则视为漏盘
        for (WmsInventoryCheckProduct product : products) {
            List<WmsInventoryCheckPdDetails> productDetails = detailMap.get(product.getId());
            if (CollUtil.isEmpty(productDetails)
                    || productDetails.stream().anyMatch(d -> d.getCheckAmount() == null || d.getBookAmount() == null)) {
                throw new ServiceException(WmsErrorCode.TAKE_STOCK_DETAIL_MISSING);
            }
        }
        // 同一仓位及批次组合仅保留一行，存在重复行时不允许提交
        Set<String> uniqueKeys = new HashSet<>();
        for (WmsInventoryCheckPdDetails detail : details) {
            String uniqueKey = detail.getCheckProductId() + ":" + detail.getPositionId() + ":"
                    + detail.getSystemBatchNo() + ":" + detail.getExternalBatchNo();
            if (!uniqueKeys.add(uniqueKey)) {
                throw new ServiceException(WmsErrorCode.TAKE_STOCK_DETAIL_DUPLICATE);
            }
        }
        // 批次维度一致性：以 IS_ENABLED_BATCH_MANAGEMENT 参数为唯一正确口径，
        // 零账面且无批次的行允许盘盈；非零账面仍必须定位原批次，不能跨批次处理盈亏。
        boolean batchEnabled = batchSwitchService.enabled();
        WmsBatchDimensionResult dimensionResult = WmsBatchDimensionValidator.check(
                batchEnabled,
                details.stream().filter(detail -> detail.getBookAmount() == null
                                || detail.getBookAmount().signum() != 0 || StrUtil.isNotBlank(detail.getSystemBatchNo()))
                        .map(WmsInventoryCheckPdDetails::getSystemBatchNo).collect(Collectors.toList()));
        if (dimensionResult == WmsBatchDimensionResult.BATCH_ENABLED_WITHOUT_BATCH_DATA) {
            WmsInventoryCheckPdDetails missingBatch = details.stream()
                    .filter(detail -> StrUtil.isBlank(detail.getSystemBatchNo())
                            && (detail.getBookAmount() == null || detail.getBookAmount().signum() != 0))
                    .findFirst().orElseThrow();
            WmsInventoryCheckProduct product = products.stream()
                    .filter(value -> Objects.equals(value.getId(), missingBatch.getCheckProductId()))
                    .findFirst().orElseThrow();
            throw new ServiceException(WmsErrorCode.TAKE_STOCK_BATCH_DIMENSION_ENABLED_WITHOUT_BATCH,
                    product.getSkuPdCode(), Objects.toString(missingBatch.getBookAmount(), ""));
        }
        if (dimensionResult == WmsBatchDimensionResult.BATCH_DISABLED_WITH_BATCH_DATA) {
            throw new ServiceException(WmsErrorCode.TAKE_STOCK_BATCH_DIMENSION_DISABLED_WITH_BATCH);
        }
        validateSubmitInventory(checkBillBase, products, details, batchEnabled);
    }

    /**
     * 仅对盘亏执行两层只读预检，盘盈不得抵扣其他仓位或批次的盘亏。
     *
     * @param bill 盘点单
     * @param products 已加载的计划产品
     * @param details 已校验完整性的盘点明细
     * @param batchEnabled 当前批次开关
     */
    private void validateSubmitInventory(WmsInventoryCheckBillBase bill, List<WmsInventoryCheckProduct> products,
                                         List<WmsInventoryCheckPdDetails> details, boolean batchEnabled) {
        List<WmsInventoryCheckPdDetails> losses = details.stream()
                .filter(detail -> detail.getBookAmount().compareTo(detail.getCheckAmount()) > 0).toList();
        if (losses.isEmpty()) {
            return;
        }
        SysWarehouse warehouse = sysWarehouseService.getById(bill.getWarehouseId());
        if (warehouse == null || !Objects.equals(warehouse.getOrgId(), bill.getOrgId())) {
            throw new ServiceException(WmsErrorCode.E44328);
        }
        Map<Long, WmsInventoryCheckProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsInventoryCheckProduct::getId, product -> product));
        // 同一 SKU 的重复产品行也要合并需求，防止分别校验时重复使用同一份可用库存。
        Map<List<Object>, List<WmsInventoryCheckPdDetails>> lossGroups = losses.stream().collect(Collectors.groupingBy(
                detail -> List.of(productMap.get(detail.getCheckProductId()).getSkuPdId(),
                        Objects.requireNonNullElse(detail.getPositionId(), NumberConstants.LONG_ZERO),
                        batchEnabled ? Objects.toString(detail.getSystemBatchNo(), "") : "",
                        batchEnabled ? Objects.toString(detail.getExternalBatchNo(), "") : ""),
                LinkedHashMap::new, Collectors.toList()));
        validateLossPositionInventory(bill, warehouse, productMap, lossGroups.values(), batchEnabled);
        Map<Long, BigDecimal> lossBySku = losses.stream().collect(Collectors.groupingBy(
                detail -> productMap.get(detail.getCheckProductId()).getSkuPdId(), LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO,
                        detail -> detail.getBookAmount().subtract(detail.getCheckAmount()), BigDecimal::add)));
        Map<Long, WmsInventoryCheckProduct> productsBySku = products.stream().collect(Collectors.toMap(
                WmsInventoryCheckProduct::getSkuPdId, product -> product, (left, right) -> left));
        validateLossReservableInventory(bill, warehouse, productsBySku, lossBySku);
    }

    /**
     * 按仓位或仓位批次批量读取余额，盘点保护不扣减可用量，盘亏允许处理过期库存。
     *
     * @param bill 盘点单
     * @param warehouse 盘点仓库
     * @param products 计划产品映射
     * @param lossGroups SKU、仓位及当前批次维度分组的盘亏明细
     * @param batchEnabled 当前批次开关
     */
    private void validateLossPositionInventory(WmsInventoryCheckBillBase bill, SysWarehouse warehouse,
                                               Map<Long, WmsInventoryCheckProduct> products,
                                               Collection<List<WmsInventoryCheckPdDetails>> lossGroups,
                                               boolean batchEnabled) {
        List<InventoryBalanceQueryItemDto> items = new ArrayList<>();
        for (List<WmsInventoryCheckPdDetails> group : lossGroups) {
            WmsInventoryCheckPdDetails detail = group.get(0);
            WmsInventoryCheckProduct product = products.get(detail.getCheckProductId());
            InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
            item.setRequestKey(String.valueOf(detail.getId()));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setWarehouseId(bill.getWarehouseId());
            item.setPositionId(Objects.requireNonNullElse(detail.getPositionId(), NumberConstants.LONG_ZERO));
            if (batchEnabled) {
                item.setSystemBatchNo(detail.getSystemBatchNo());
                // 空字符串精确匹配未提供外部批次号的分组，不能传 null 放宽为全部外部批次。
                item.setExternalBatchNo(Objects.toString(detail.getExternalBatchNo(), ""));
            }
            items.add(item);
        }
        List<InventoryBalanceRespDto> balances = wmsInvRemoteQueryService.balanceBatchQuery(bill.getOrgId(), items, true);
        if (balances == null) {
            throw new ServiceException(WmsErrorCode.E44426);
        }
        Map<String, InventoryBalanceRespDto> balanceMap = balances.stream()
                .collect(Collectors.toMap(InventoryBalanceRespDto::getRequestKey, row -> row));
        for (List<WmsInventoryCheckPdDetails> group : lossGroups) {
            WmsInventoryCheckPdDetails detail = group.get(0);
            InventoryBalanceRespDto balance = balanceMap.get(String.valueOf(detail.getId()));
            if (balance == null || balance.getAvailableQty() == null) {
                throw new ServiceException(WmsErrorCode.E44426);
            }
            BigDecimal loss = group.stream().map(row -> row.getBookAmount().subtract(row.getCheckAmount()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (loss.compareTo(balance.getAvailableQty()) > 0) {
                String position = StrUtil.blankToDefault(detail.getPositionCode(), "—");
                if (batchEnabled) {
                    position += " / " + detail.getSystemBatchNo() + " / "
                            + StrUtil.blankToDefault(detail.getExternalBatchNo(), "—");
                }
                String positionMessageKey = batchEnabled ? "wms.stocktake.loss.positionBatch" : "wms.stocktake.loss.position";
                position = messageSource.getMessage(positionMessageKey, new Object[]{position}, UserLocaleContextHolder.getLocale());
                throw new ServiceException(WmsErrorCode.TAKE_STOCK_LOSS_POSITION_INSUFFICIENT,
                        products.get(detail.getCheckProductId()).getSkuPdCode(), warehouse.getWarehouseName(),
                        position, loss.toPlainString(), balance.getAvailableQty().toPlainString());
            }
        }
    }

    /**
     * 按 SKU 合计盘亏校验组织可占额度，与动作 25 的占用准入口径保持一致。
     *
     * @param bill 盘点单，仅用于只读查询身份，不建立真实占用
     * @param warehouse 盘点仓库，限定组织可占额度的仓库类型
     * @param products SKU 到计划产品的映射
     * @param lossBySku 每个 SKU 的盘亏合计
     */
    private void validateLossReservableInventory(WmsInventoryCheckBillBase bill, SysWarehouse warehouse,
                                                 Map<Long, WmsInventoryCheckProduct> products,
                                                 Map<Long, BigDecimal> lossBySku) {
        ReservationBillInfoDto reservationBill = new ReservationBillInfoDto();
        reservationBill.setReservationBillType(BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET.getValue());
        reservationBill.setReservationBillId(bill.getCheckId());
        reservationBill.setReservationBillCode(bill.getCheckCode());
        reservationBill.setReservationBillCreatorId(bill.getCreateBy());
        List<ReservableQuantityCheckItemDto> items = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> loss : lossBySku.entrySet()) {
            WmsInventoryCheckProduct product = products.get(loss.getKey());
            ReservationBillProductInfoDto billProduct = new ReservationBillProductInfoDto();
            billProduct.setReservationBillPdId(product.getId());
            billProduct.setLineKey(String.valueOf(loss.getKey()));
            ReservableQuantityCheckItemDto item = new ReservableQuantityCheckItemDto();
            item.setRequestKey(billProduct.getLineKey());
            item.setReservationBill(reservationBill);
            item.setReservationBillProduct(billProduct);
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setStockUpType(NumberConstants.INTEGER_ZERO);
            item.setTargetReservationQuantity(loss.getValue());
            // 不传仓库、仓位、批次，避免指定货源规划因当前盘点保护而把可用量过滤为零。
            items.add(item);
        }
        ReservableQuantityCheckReqDto request = new ReservableQuantityCheckReqDto();
        request.setOrgId(bill.getOrgId());
        request.setIncludeExpiredInventory(true);
        request.setItems(items);
        ReservableQuantityCheckRespDto response = wmsInvRemoteQueryService.checkReservableQuantity(request);
        if (response == null || response.getItems() == null) {
            throw new ServiceException(WmsErrorCode.E44426);
        }
        Map<String, ReservableQuantityCheckItemRespDto> resultMap = response.getItems().stream()
                .collect(Collectors.toMap(ReservableQuantityCheckItemRespDto::getRequestKey, row -> row));
        for (ReservableQuantityCheckItemDto item : items) {
            ReservableQuantityCheckItemRespDto result = resultMap.get(item.getRequestKey());
            if (result == null || result.getOrganizationReservableQty() == null || result.getOrganizationEnough() == null) {
                throw new ServiceException(WmsErrorCode.E44426);
            }
            if (!Boolean.TRUE.equals(result.getOrganizationEnough())
                    || item.getTargetReservationQuantity().compareTo(result.getOrganizationReservableQty()) > 0) {
                throw new ServiceException(WmsErrorCode.TAKE_STOCK_LOSS_RESERVABLE_INSUFFICIENT,
                        products.get(item.getSkuPdId()).getSkuPdCode(), item.getTargetReservationQuantity().toPlainString(),
                        result.getOrganizationReservableQty().toPlainString());
            }
        }
    }

    /**
     * 取消提交
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> unSubmit(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST);
        }
        verifyCheckAuth(checkBillBase);
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(checkBillBase.getCheckState())) {
            return BaseResult.ofFail(WmsErrorCode.SELECT_ORDER_CANNOT_CANCEL_SUBMIT);
        }

        if (!PcsFlowStateEnum.PENDING.getCode().equals(checkBillBase.getFlowState())) {
            return BaseResult.ofFail(WmsErrorCode.SELECT_ORDER_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                    .set(WmsInventoryCheckBillBase::getCheckState, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(WmsInventoryCheckBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                    .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                    .eq(WmsInventoryCheckBillBase::getCheckId, id));
            return BaseResult.ofSuccess();
        }
        return result;
    }

    /**
     * 开始盘点按钮权限判断
     *
     * @param id 盘点单id
     * @return 是否可以操作
     */
    public BaseResult<Object> startPermissionJudgment(Long id) {
        WmsInventoryCheckBillBase checkBillBase = billMapper.selectById(id);
        if (ObjectUtil.isNull(checkBillBase)) {
            return BaseResult.ofFail(WmsErrorCode.SELECTED_DATA_NOT_EXIST.getCode(),
                    WmsErrorCode.SELECTED_DATA_NOT_EXIST.getMessage(), Boolean.FALSE);
        }
        // 权限判断，只有盘点人可以点击开始盘点
        verifyCheckAuth(checkBillBase);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 盘点人权限判断
     *
     * @param checkBillBase 盘点单信息
     */
    private void verifyCheckAuth(WmsInventoryCheckBillBase checkBillBase) {
        Long count = checkerService.getBaseMapper().selectCount(new LambdaQueryWrapper<WmsInventoryCheckerRelation>()
                .eq(WmsInventoryCheckerRelation::getPlanId, checkBillBase.getSourceOrderId())
                .eq(WmsInventoryCheckerRelation::getCheckerId, SecurityUtil.getUser().getUserId()));
        if (NumberConstants.LONG_ZERO.equals(count)) {
            throw new ServiceException(WmsErrorCode.SELECT_ORDER_CANNOT_OPERATION);
        }
    }

    /**
     * 根据盘点单id查询生成的其他出入库查询
     *
     * @param id   盘点单id
     * @param page 分页参数
     * @return 是否成功
     */
    public BaseResult<WmsProfitLossRespVo> listOtherWarehouseReceipts(Long id, PageVO page) {
        WmsOtherReqVo request = new WmsOtherReqVo();
        request.setCheckId(id);
        request.setPageNum(page.getPageNum());
        request.setPageSize(page.getPageSize());
        Page<WmsOtherInOrder> profitPage = wmsOtherInOrderService.getOrderPage(request).getData();
        Page<WmsOtherOutOrder> lossPage = wmsOtherOutOrderService.getOrderPage(request).getData();
        WmsProfitLossRespVo result = new WmsProfitLossRespVo();
        result.setCurrent(page.getPageNum());
        result.setProfitList(new ArrayList<>(profitPage.getRecords()));
        result.setLossList(new ArrayList<>(lossPage.getRecords()));
        result.setSize(profitPage.getSize() + lossPage.getSize());
        result.setTotal(Math.max(profitPage.getTotal(), lossPage.getTotal()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 盘点单提交
     *
     * @param checkBillBase 盘点单基础信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsInventoryCheckBillBase checkBillBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(checkBillBase.getInstanceId());
        p.setFormId(checkBillBase.getCheckId());
        p.setFormCode(checkBillBase.getCheckCode());
        p.setPreparedBy(checkBillBase.getCreateBy());
        p.setPreparedName(checkBillBase.getCreateName());
        p.setBillType(BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET.getValue());
        p.setBizFormData(checkBillBase);
        return p;
    }
}
