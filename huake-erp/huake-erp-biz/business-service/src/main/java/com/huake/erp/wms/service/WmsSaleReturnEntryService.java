package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleReturnOrderMapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryPositionSel;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionGenerateVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryBatchEditReqVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryReqVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryUpsertVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryPageVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryPrintVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 退货入库单业务层
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.SALE_RETURN_ENTRY_SHEET, dataCode = "saleReturnEntry")
public class WmsSaleReturnEntryService extends ServiceImpl<WmsSaleReturnEntryMapper, WmsSaleReturnEntry>
        implements IBizPrintService, IFileObjService {
    @Resource
    private WmsSaleReturnEntryProductService entryProductService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsInQualityInspectionService inQualityInspectionService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private BizSaleReturnOrderMapper saleReturnOrderMapper;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsAutoReturnEntryService wmsAutoReturnEntryService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private SysWarehousePositionService warehousePositionService;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;

    private static void fillBaseInfo(WmsSaleReturnEntryPrintVo.PrintBaseInfo printBaseInfo,
                                     WmsSaleReturnEntry base,
                                     WmsSaleReturnEntryPrintVo printResp) {
        printBaseInfo.setBillCode(base.getBillCode());
        printBaseInfo.setPreparedName(base.getPreparedName());
        printBaseInfo.setBillDate(base.getBillDate());
        printBaseInfo.setSourceBillCode(base.getSourceBillCode());
        printResp.setBaseInfo(printBaseInfo);
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsSaleReturnEntry orderBase = baseMapper.selectById(orderId);
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        WmsSaleReturnEntryInfoVo infoVo = getInfo(orderId).getData();
        if (infoVo == null) {
            return null;
        }
        WmsSaleReturnEntryPrintVo printResp = new WmsSaleReturnEntryPrintVo();
        printResp.setFormId(orderId);
        WmsSaleReturnEntry wmsEntryBase = infoVo.getEntry();
        WmsSaleReturnEntryPrintVo.PrintBaseInfo printBaseInfo = new WmsSaleReturnEntryPrintVo.PrintBaseInfo();
        fillBaseInfo(printBaseInfo, wmsEntryBase, printResp);
        List<WmsSaleReturnEntryProduct> products = infoVo.getProducts();
        List<WmsSaleReturnEntryPrintVo.PrintProductInfo> printProductInfos = new ArrayList<>();
        for (WmsSaleReturnEntryProduct product : products) {
            WmsSaleReturnEntryPrintVo.PrintProductInfo printProductInfo = new WmsSaleReturnEntryPrintVo.PrintProductInfo();
            fillProductInfo(product, printProductInfo, wmsEntryBase);
            printProductInfos.add(printProductInfo);
        }
        printResp.setProducts(printProductInfos);
        //修改装箱单打印状态及打印次数
        WmsSaleReturnEntry base = baseMapper.selectById(orderId);
        printResp.setPrintOrgId(wmsEntryBase.getOrgId());
        printResp.setPrintUserId(base.getPreparedBy());
        printResp.setOrderFlowStatus(wmsEntryBase.getFlowState());
        printResp.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(wmsEntryBase.getInstanceId()));
        return printResp;
    }

    /**
     * 选单
     *
     * @return 选单列表
     */

    private void fillProductInfo(WmsSaleReturnEntryProduct product,
                                 WmsSaleReturnEntryPrintVo.PrintProductInfo printProductInfo,
                                 WmsSaleReturnEntry base) {
        printProductInfo.setPdCode(product.getPdCode());
        printProductInfo.setSkuPdCode(product.getSkuPdCode());
        printProductInfo.setPdCnName(product.getPdCnName());
        printProductInfo.setPdCnModel(product.getPdCnModel());
        printProductInfo.setWarehouseName(base.getWarehouseName());
        printProductInfo.setWarehouseEntryCount(Objects.isNull(product.getWarehouseEntryCount())
                ? null : product.getWarehouseEntryCount().stripTrailingZeros().toPlainString());
        printProductInfo.setEntryUnitPrice(product.getEntryUnitPrice());
    }

    private static void setData(WmsSaleReturnEntryReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public BaseResult<Boolean> getExcessStorageParams() {
        String paramKey = SysParamKeyEnum.ALLOW_EXCESS_PUT_STORAGE.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return BaseResult.ofSuccess(Boolean.valueOf(paramSetting.getParamValue()));
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public Boolean getInQualityParams() {
        String paramKey = SysParamKeyEnum.IN_QUALITY_INSPECTION.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return Boolean.valueOf(paramSetting.getParamValue());
    }

    /**
     * 送检
     *
     * @param upsertVo rucan
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> sendInspection(WmsSaleReturnEntryUpsertVo upsertVo) {
        log.info("entryOrder sendInspection, upsertVo:{}", upsertVo);
        List<WmsSaleReturnEntryProduct> products = upsertVo.getProducts();
        WmsSaleReturnEntry newBase = upsertVo.getEntry();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (newBase.getEntryId() == null || newBase.getEntryId() == 0) {
            newBase.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            newBase.setEntryId(IdWorker.getId());
            BaseResult<Object> addResult = add(upsertVo);
            if (!addResult.isSuccess()) {
                return addResult;
            }
        } else {
            WmsSaleReturnEntry oldBase = getById(newBase.getEntryId());
            // 生成入库检验单
            BaseResult<Object> result = checkInspection(oldBase, upsertVo.getProducts(), newBase);
            if (!result.isSuccess()) {
                return result;
            }
            Integer dbInspectionStatus = oldBase.getInspectionStatus();
            BeanUtil.copyProperties(newBase, oldBase);
            if (Objects.isNull(oldBase.getCooperationBy())) {
                oldBase.setCooperationBy(NumberConstants.LONG_ZERO);
            }
            oldBase.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
            if (!update(oldBase, new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                    .eq(WmsSaleReturnEntry::getEntryId, oldBase.getEntryId())
                    .eq(dbInspectionStatus != null, WmsSaleReturnEntry::getInspectionStatus, dbInspectionStatus)
                    .isNull(dbInspectionStatus == null, WmsSaleReturnEntry::getInspectionStatus))) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            entryProductService.editProducts(products, oldBase.getEntryId());
        }
        //全部免檢則直接为已检验已合格,无需生成检验单
        Set<Long> pdIds = products.stream().map(WmsSaleReturnEntryProduct::getPdId).collect(Collectors.toSet());
        List<PdInfoInventory> inventoryByPdIds = pdInfoInventoryService
                .getInventoryByPdIds(CollUtil.newArrayList(pdIds));
        if ((CollUtil.isEmpty(inventoryByPdIds) || inventoryByPdIds.size() != pdIds.size())) {
            throw new ServiceException(ProductErrorCode.E59307);
        }
        WmsInQualityInspectionGenerateVo generateVo = new WmsInQualityInspectionGenerateVo();
        generateVo.setSourceBillId(newBase.getEntryId());
        generateVo.setSourceBillCode(newBase.getBillCode());
        generateVo.setEntrySourceType(newBase.getSourceBillType());
        generateVo.setSourceBillType(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        generateVo.setEntryType(newBase.getEntryType());
        generateVo.setSourceBillUserName(newBase.getPreparedName());
        generateVo.setSourceBillUserId(newBase.getPreparedBy());
        inQualityInspectionService.generateInQualityInspection(generateVo);
        return BaseResult.ofSuccess("已送检,请相关人员开始质检!");
    }

    /**
     * 查询源制单人
     *
     * @return 制单人
     */
    public BaseResult<Page<SysUserListVo>> getPrepared(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUserListVo> data = baseMapper.getPrepared(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询源制单人
     *
     * @return 制单人
     */
    public BaseResult<Page<SysUserListVo>> getSourceCreate(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUserListVo> data = baseMapper.getSourceCreate(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询协作人
     *
     * @return 协作人
     */
    public BaseResult<Page<SysUserListVo>> cooper(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUserListVo> data = baseMapper.cooper(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询创建人
     *
     * @return 创建人
     */
    public BaseResult<Page<SysUserListVo>> creator(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUserListVo> creator = baseMapper.creator(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.getRecords().forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creator);
    }


    /**
     * 查询退货入库单产品信息
     *
     * @param id 单据主键
     * @return 查询结果
     */
    public BaseResult<Page<WmsSaleReturnEntryProduct>> getProductPage(Long id, PageVO pageVO) {
        WmsSaleReturnEntry base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.E44474);
        }
        boolean batchEnabled = batchSwitchService.enabled();
        Page<WmsSaleReturnEntryProduct> resultPage = entryProductService.getProductPage(id,
                new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), batchEnabled);
        List<WmsSaleReturnEntryProduct> productPage = resultPage.getRecords();
        if (CollUtil.isNotEmpty(productPage)
                && Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(base, productPage, batchEnabled);
        } else {
            if (batchEnabled) {
                entryProductService.fillPositions(productPage);
            } else {
                entryProductService.fillSkuAggPositions(id, productPage);
            }
            Integer status = processOperation.getFlowStateMap(CollUtil.toList(id)).get(id);
            if (CollUtil.isNotEmpty(productPage) && (Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(base.getWarehouseId());
                if (Objects.nonNull(warehouse) && Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    positionFilter(productPage);
                }
            }
        }
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 过滤被禁用仓位、获取主键集合
     *
     * @param productList 产品
     */
    private Set<Long> positionFilter(List<WmsSaleReturnEntryProduct> productList) {
        // 筛除已禁用仓位
        //转化为一维列表
        List<WmsSaleReturnEntryPositionSel> positionSelList = productList.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getPositionSelList()))
                .flatMap(p -> p.getPositionSelList().stream())
                .toList();
        // 如果没有选仓位就跳过
        if (CollUtil.isEmpty(positionSelList)) {
            return CollUtil.newHashSet();
        }
        //获取所有仓位id
        Set<Long> fIds = positionSelList.stream()
                .map(WmsSaleReturnEntryPositionSel::getPositionId)
                .collect(Collectors.toSet());

        //查询仓位
        List<SysWarehousePosition> positions = warehousePositionService.listByIds(fIds);
        Set<Long> delIds = new HashSet<>();
        if (CollUtil.isEmpty(positions)) {
            productList.forEach(p -> {
                if (CollUtil.isNotEmpty(p.getPositionSelList())) {
                    p.setPositionSelList(new ArrayList<>());
                    delIds.addAll(new ArrayList<>(p.getPositionSelList().stream()
                            .map(WmsSaleReturnEntryPositionSel::getPositionSelId).toList()));
                }
            });
        }
        //过滤已禁用仓位
        positions = positions.stream()
                .filter(p -> Objects.equals(EnableDisableEnum.DISABLE.getValue(), p.getStatus()))
                .toList();
        if (CollUtil.isEmpty(positions)) {
            return CollUtil.newHashSet();
        }
        //获取已禁用仓位id
        fIds = positions.stream().map(SysWarehousePosition::getId).collect(Collectors.toSet());
        Set<Long> finalFIds = fIds;
        productList.forEach(p -> {
            List<WmsSaleReturnEntryPositionSel> freightSpaces = p.getPositionSelList();
            if (CollUtil.isEmpty(freightSpaces)) {
                return;
            }
            //删除已禁用仓位,保留启用仓位
            delIds.addAll(new ArrayList<>(freightSpaces.stream()
                    .filter(f -> CollUtil.contains(finalFIds, f.getPositionId()))
                    .map(WmsSaleReturnEntryPositionSel::getPositionSelId).toList()));
            p.setPositionSelList(freightSpaces.stream()
                    .filter(f -> !CollUtil.contains(delIds, f.getPositionSelId()))
                    .toList());
        });
        return delIds;
    }

    /**
     * 已完成时，以 WMS 实际入库落位为事实来源，复用公共组装器按仓位、系统批次、外部批次汇总。
     */
    private void applyWmsActualPositions(WmsSaleReturnEntry entry, List<WmsSaleReturnEntryProduct> products,
                                         boolean batchEnabled) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 关批次模式：合并行无真实行 ID，改用隐藏批次行查询 WMS 实际落位。
        // 隐藏批次行 pdId/skuPdId 为快照关联字段（exist=false），直查产品表恒为 null，
        // 会致 WMS 落位查询行锚缺失且 groupPdSkuPd 聚合键恒为 nullnull 匹配不到合并行；须联查快照并排序保持行序
        List<WmsSaleReturnEntryProduct> lines = batchEnabled ? products
                : entryProductService.getProductByOrderId(entry.getEntryId());
        if (!batchEnabled) {
            lines.sort(Comparator.comparing(WmsSaleReturnEntryProduct::getId));
        }
        if (CollUtil.isEmpty(lines)) {
            products.forEach(product -> product.setPositionSelList(new ArrayList<>()));
            return;
        }
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(entry.getOrgId(),
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                entry.getPreparedBy(), lines.stream().map(product -> WmsActualReceiptProductLineReqVo.of(
                        product.getId(), product.getPdId(), product.getSkuPdId())).toList());
        Map<Long, List<WmsActualReceiptPositionRespVo>> byProduct =
                wmsActualReceiptPositionAssembler.queryNetPositions(command);
        if (batchEnabled) {
            products.forEach(product -> attachActualPositions(product, byProduct.get(product.getId())));
            return;
        }
        // 关批次模式：隐藏行实际落位先转为仓位选择，再按SKU聚合挂回合并行
        Map<String, List<WmsSaleReturnEntryPositionSel>> selBySku = new LinkedHashMap<>();
        for (WmsSaleReturnEntryProduct line : lines) {
            selBySku.computeIfAbsent(line.groupPdSkuPd(), k -> new ArrayList<>())
                    .addAll(toPositionSel(line, byProduct.getOrDefault(line.getId(), List.of())));
        }
        products.forEach(product -> product.setPositionSelList(
                mergePositionSel(product, selBySku.getOrDefault(product.groupPdSkuPd(), new ArrayList<>()))));
    }

    private void attachActualPositions(WmsSaleReturnEntryProduct product,
                                       List<WmsActualReceiptPositionRespVo> positions) {
        if (CollUtil.isEmpty(positions)) {
            product.setPositionSelList(new ArrayList<>());
            return;
        }
        product.setPositionSelList(toPositionSel(product, positions));
    }

    private List<WmsSaleReturnEntryPositionSel> toPositionSel(WmsSaleReturnEntryProduct product,
                                                              List<WmsActualReceiptPositionRespVo> positions) {
        return positions.stream().map(position -> {
            WmsSaleReturnEntryPositionSel sel = new WmsSaleReturnEntryPositionSel();
            sel.setPdRelatedId(product.getId());
            sel.setOrderId(product.getOrderId());
            sel.setPositionId(position.getPositionId());
            sel.setCount(position.getQuantity());
            sel.setSystemBatchNo(position.getSystemBatchNo());
            sel.setSystemBatchType(position.getSystemBatchType());
            sel.setExternalBatchNo(position.getExternalBatchNo());
            sel.setProductionDate(position.getProductionDate());
            sel.setExpiryDate(position.getExpiryDate());
            sel.setPositionCode(position.getPositionCode());
            sel.setWarehouseAreaId(position.getWarehouseAreaId());
            sel.setWarehouseShelfId(position.getWarehouseShelfId());
            sel.setWarehouseAreaName(position.getWarehouseAreaName());
            sel.setWarehouseShelfName(position.getWarehouseShelfName());
            return sel;
        }).toList();
    }

    /**
     * 关批次模式：产品行按产品和 SKU合并，数量求和、行 id 取分组最小值、来源批次字段隐藏，仓位同步合并。
     */
    private List<WmsSaleReturnEntryProduct> mergeSkuProducts(List<WmsSaleReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return products;
        }
        products.sort(Comparator.comparing(WmsSaleReturnEntryProduct::getId));
        Map<String, List<WmsSaleReturnEntryProduct>> groups = products.stream()
                .collect(Collectors.groupingBy(WmsSaleReturnEntryProduct::groupPdSkuPd,
                        LinkedHashMap::new, Collectors.toList()));
        List<WmsSaleReturnEntryProduct> mergedList = new ArrayList<>(groups.size());
        for (List<WmsSaleReturnEntryProduct> group : groups.values()) {
            WmsSaleReturnEntryProduct merged = group.get(0);
            BigDecimal orderNum = BigDecimal.ZERO;
            BigDecimal unEntryCount = BigDecimal.ZERO;
            BigDecimal warehouseEntryCount = BigDecimal.ZERO;
            BigDecimal arrivalCount = BigDecimal.ZERO;
            BigDecimal qualifiedNum = BigDecimal.ZERO;
            List<WmsSaleReturnEntryPositionSel> positions = new ArrayList<>();
            for (WmsSaleReturnEntryProduct row : group) {
                orderNum = orderNum.add(nvl(row.getOrderNum()));
                unEntryCount = unEntryCount.add(nvl(row.getUnEntryCount()));
                warehouseEntryCount = warehouseEntryCount.add(nvl(row.getWarehouseEntryCount()));
                arrivalCount = arrivalCount.add(nvl(row.getArrivalCount()));
                qualifiedNum = qualifiedNum.add(nvl(row.getQualifiedNum()));
                if (CollUtil.isNotEmpty(row.getPositionSelList())) {
                    positions.addAll(row.getPositionSelList());
                }
            }
            merged.setOrderNum(orderNum);
            merged.setUnEntryCount(unEntryCount);
            merged.setWarehouseEntryCount(warehouseEntryCount);
            merged.setArrivalCount(arrivalCount);
            merged.setQualifiedNum(qualifiedNum);
            merged.setSourceSaleReturnProductBatchId(null);
            merged.setSourceReturnableBatchKey("");
            merged.setSourceOutboundBillType(null);
            merged.setSourceOutboundBillId(null);
            merged.setSourceOutboundBillCode("");
            merged.setSourceOutboundLineId(null);
            merged.setSourceSystemBatchNo("");
            merged.setSourceSystemBatchType(null);
            merged.setSourceExternalBatchNo("");
            merged.setSourceProductionDate(null);
            merged.setSourceExpiryDate(null);
            merged.setPositionSelList(mergePositionSel(merged, positions));
            mergedList.add(merged);
        }
        return mergedList;
    }

    /**
     * 关批次模式：仓位按仓位合并求和并隐藏批次字段。
     */
    private List<WmsSaleReturnEntryPositionSel> mergePositionSel(WmsSaleReturnEntryProduct merged,
                                                                 List<WmsSaleReturnEntryPositionSel> positions) {
        if (CollUtil.isEmpty(positions)) {
            return new ArrayList<>();
        }
        Map<Long, WmsSaleReturnEntryPositionSel> byPosition = new LinkedHashMap<>();
        for (WmsSaleReturnEntryPositionSel sel : positions) {
            WmsSaleReturnEntryPositionSel agg = byPosition.get(sel.getPositionId());
            if (agg == null) {
                agg = new WmsSaleReturnEntryPositionSel();
                agg.setPdRelatedId(merged.getId());
                agg.setOrderId(merged.getOrderId());
                agg.setPositionId(sel.getPositionId());
                agg.setCount(nvl(sel.getCount()));
                agg.setPositionCode(sel.getPositionCode());
                agg.setWarehouseAreaId(sel.getWarehouseAreaId());
                agg.setWarehouseShelfId(sel.getWarehouseShelfId());
                agg.setWarehouseAreaName(sel.getWarehouseAreaName());
                agg.setWarehouseShelfName(sel.getWarehouseShelfName());
                byPosition.put(sel.getPositionId(), agg);
                continue;
            }
            agg.setCount(agg.getCount().add(nvl(sel.getCount())));
        }
        return new ArrayList<>(byPosition.values());
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 仅本次入库数量均为零时允许换货重检，避免旧页面回退已检验状态。
     *
     * @param currentStatus 库中检验状态
     * @param request 页面单头
     * @return 允许保存的检验状态
     */
    private Integer resolveSaveInspectionStatus(Integer currentStatus, WmsSaleReturnEntry request) {
        if (Objects.equals(currentStatus, WmsInspectionStatusEnum.VERIFIED.getValue())
                && Objects.equals(request.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())) {
            List<WmsSaleReturnEntryProduct> savedProducts = entryProductService.list(new LambdaQueryWrapper<WmsSaleReturnEntryProduct>()
                    .select(WmsSaleReturnEntryProduct::getWarehouseEntryCount)
                    .eq(WmsSaleReturnEntryProduct::getOrderId, request.getEntryId()));
            if (CollUtil.isEmpty(savedProducts) || savedProducts.stream().anyMatch(p ->
                    p.getWarehouseEntryCount() != null && p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) != 0)) {
                return currentStatus;
            }
        }
        return WmsInspectionStatusEnum.resolveSaveStatus(currentStatus, request.getInspectionStatus());
    }

    private BaseResult<Object> checkInspection(WmsSaleReturnEntry oldBase,
                                               List<WmsSaleReturnEntryProduct> products,
                                               WmsSaleReturnEntry wmsEntryBase) {
        if (ObjectUtil.isNull(oldBase)) {
            return BaseResult.ofFail(WmsErrorCode.E44474);
        }
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.CANNOT_SEND_FOR_INSPECTION_PD_EMPTY);
        }
        if (Objects.equals(oldBase.getInspectionStatus(), WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue())
                || (Objects.equals(oldBase.getInspectionStatus(), WmsInspectionStatusEnum.VERIFIED.getValue())
                && !Objects.equals(resolveSaveInspectionStatus(oldBase.getInspectionStatus(), wmsEntryBase),
                        WmsInspectionStatusEnum.NO_INSPECTION.getValue()))) {
            return BaseResult.ofFail(WmsErrorCode.CURRENT_DOCUMENTS_HAVE_BEEN_SENT_FOR_INSPECTION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * @param id 主键
     * @return 详情
     */
    public BaseResult<WmsSaleReturnEntryInfoVo> getInfo(Long id) {
        WmsSaleReturnEntryInfoVo info = new WmsSaleReturnEntryInfoVo();
        WmsSaleReturnEntry entry = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(entry)
                || !Objects.equals(entry.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        boolean batchEnabled = batchSwitchService.enabled();
        setCreateName(entry);
        List<WmsSaleReturnEntryProduct> productList = entryProductService.getProductRespByOrderId(id);
        if (CollUtil.isNotEmpty(productList)
                && Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            if (!batchEnabled) {
                productList = mergeSkuProducts(productList);
            }
            applyWmsActualPositions(entry, productList, batchEnabled);
        } else {
            Integer status = entry.getFlowState();
            if (CollUtil.isNotEmpty(productList)
                    && (Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
                if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    entry.setWarehouseId(null);
                    entry.setWarehouseName(null);
                    productList.forEach(p -> p.setPositionSelList(CollUtil.newArrayList()));
                } else {
                    positionFilter(productList);
                }
            }
        }
        if (!batchEnabled && !Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            productList = mergeSkuProducts(productList);
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(entry),
                WmsSaleReturnEntry::getWarehouseId, WmsSaleReturnEntry::setWarehouseName);
        info.setEntry(entry);
        info.setProducts(productList);
        return BaseResult.ofSuccess(info);
    }

    private void setCreateName(WmsSaleReturnEntry byId) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (Objects.nonNull(byId.getCreateBy())) {
            if (Objects.equals(byId.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                byId.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            } else {
                SysUser sysUser = userQueryService.getUserById(byId.getCreateBy());
                if (Objects.nonNull(sysUser)) {
                    byId.setCreateName(sysUser.getRealName());
                }
            }
        }
        if (Objects.nonNull(byId.getCooperationBy())) {
            if (Objects.equals(byId.getCooperationBy(), NumberConstants.LONG_ZERO)) {
                byId.setCooperationName("");
            } else {
                SysUser sysUser = userQueryService.getUserById(byId.getCooperationBy());
                if (Objects.nonNull(sysUser)) {
                    byId.setCooperationName(sysUser.getRealName());
                }
            }
        }
        byId.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(byId.getEntryType()), locale));
        byId.setSourceBillTypeName(i18nConverter.convertConstant(byId.getSourceBillType(), locale));
    }

    /**
     * @param upsertVo 修改入参
     * @return 修改是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(WmsSaleReturnEntryUpsertVo upsertVo) {
        WmsSaleReturnEntry base = upsertVo.getEntry();
        WmsSaleReturnEntry entryBase = baseMapper.selectById(base.getEntryId());
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        Integer dbInspectionStatus = entryBase.getInspectionStatus();
        List<WmsSaleReturnEntryProduct> products = upsertVo.getProducts();
        //将审核驳回的流程改为未提交
        if (Objects.equals(processOperation.getFlowStateMap(CollUtil.toList(base.getEntryId())).get(base.getEntryId()),
                PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(base.getEntryId());
        }
        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation
                .checkProcessStatusIsCanBeEdit(base.getEntryId());
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }

        if (Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), entryBase.getBillStatus())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        BeanUtil.copyProperties(base, entryBase);
        // 保留已送检状态，兼容质检开关调整与既有换货重检
        entryBase.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, base));
        if (Objects.isNull(entryBase.getCooperationBy())) {
            entryBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
        if (!update(entryBase, new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getEntryId, entryBase.getEntryId())
                .eq(dbInspectionStatus != null, WmsSaleReturnEntry::getInspectionStatus, dbInspectionStatus)
                .isNull(dbInspectionStatus == null, WmsSaleReturnEntry::getInspectionStatus))) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (CollUtil.isNotEmpty(products)) {
            entryProductService.editProducts(products, base.getEntryId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 新增
     *
     * @param upsertVo 新增入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(@Validated WmsSaleReturnEntryUpsertVo upsertVo) {
        WmsSaleReturnEntry base = upsertVo.getEntry();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .eq(WmsSaleReturnEntry::getBillCode, base.getBillCode()).eq(WmsSaleReturnEntry::getOrgId, user.getOrgId()));
        if (count > NumberConstants.INTEGER_ZERO) {
            throw new ServiceException(WmsErrorCode.E44473);
        }
        List<WmsSaleReturnEntryProduct> products = upsertVo.getProducts();
        if (BizCommonCheckUtils.isNewOrder(base.getEntryId())) {
            base.setEntryId(IdWorker.getId());
        }
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.SALE_RETURN_ENTRY_SHEET,
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), user.getOrgId(), user.getTenantId())));
        base.setOrgId(user.getOrgId());
        base.setTenantId(user.getTenantId());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        if (Objects.isNull(base.getBillStatus())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(base.getCooperationBy())) {
            base.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        base.setBillDate(new Date());
        products.forEach(p -> {
            p.setEntryUnitPrice(null);
            p.setEntryCost(null);
        });

        // 如果是新增
        // 保存退货入库单关联产品&更新入库产品库存信息
        entryProductService.saveEntryProductAndFreightSpaces(products, base.getEntryId());
        orderTraceService.insert(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), base.getSourceBillId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(base.getEntryId(), base.getBillCode(), upsertVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(baseMapper.insert(base));
    }

    /**
     * 取消提交退货入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> countermandSubmit(Long id) {
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                    .set(WmsSaleReturnEntry::getBillStatus,
                            BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(WmsSaleReturnEntry::getFlowState,
                            PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(WmsSaleReturnEntry::getEntryId, id));
        }
        return cancel;
    }

    /**
     * @param reqVo 请求入参对象
     * @return 详情
     */

    public BaseResult<Page<WmsSaleReturnEntryPageVo>> getPage(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<WmsSaleReturnEntryPageVo> page = baseMapper.getEntryList(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(page.getRecords())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(r.getEntryType()), locale));
                r.setSourceBillTypeName(i18nConverter.convertConstant(r.getSourceBillType(), locale));
                if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    r.setCreateName(systemCreator);
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<WmsSaleReturnEntryPageVo>> getPageNoPermission(WmsSaleReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<WmsSaleReturnEntryPageVo> page = baseMapper.getEntryListNoPermission(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(page.getRecords())) {
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType()));
                r.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceBillType()));
            });
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * @param upsertVo 提交审核入参对象
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(WmsSaleReturnEntryUpsertVo upsertVo) {
        log.info("entry submit...,params：{}", upsertVo);
        WmsSaleReturnEntry entryBase = upsertVo.getEntry();
        // 校验当前是否有盘点单正在盘点,如果有则不允许提交
        RecordTimeUtil.task("entry submit task..");
        RecordTimeUtil.start("entry check warehouse..");
        // 全盘判断该仓库是否已结束盘点
        takeStockBillService.checkWarehouse(entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry update base...");
        List<WmsSaleReturnEntryProduct> products = upsertVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_PRODUCT_NOT_EMPTY);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry check product...");
        checkProduct(products, entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        String lockKey = RedisDataKeyEnum.SALE_RETURN_ENTRY_IS_OPERATING
                .getRealKey(entryBase.getTenantId(), entryBase.getOrgId(), entryBase.getEntryId());
        // 尝试获取分布式锁
        if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.SALE_RETURN_ENTRY_IS_OPERATING.getExpire()))) {
            //键不存在：设置键值对,并返回 true 表示设置成功。
            //键已存在：不进行任何操作,并返回 false 表示设置失败
            return BaseResult.ofFail(WmsErrorCode.SALE_RETURN_ENTRY_IS_BEING_OPERATED);
        }

        try {
            if (BizCommonCheckUtils.isNewOrder(entryBase.getEntryId())) {
                log.info("entry direction submit...");
                entryBase.setEntryId(IdWorker.getId());
                entryBase.setWmsInboundOperationId("ERP-SALE-RETURN-INBOUND-" + entryBase.getEntryId());
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                BaseResult<Object> addResult = add(upsertVo);
                if (!addResult.isSuccess()) {
                    return addResult;
                }
            } else {
                WmsSaleReturnEntry base = baseMapper.selectById(entryBase.getEntryId());
                //校验已删除数据
                BaseResult<Object> result = checkSubmitEntry(base);
                if (!result.isSuccess()) {
                    return result;
                }
                //  2023/4/4 更新数据入库
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                Integer dbInspectionStatus = base.getInspectionStatus();
                BeanUtil.copyProperties(entryBase, base);
                base.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, entryBase));
                entryBase.setInspectionStatus(base.getInspectionStatus());
                if (base.getWmsInboundOperationId() == null || base.getWmsInboundOperationId().isBlank()) {
                    base.setWmsInboundOperationId("ERP-SALE-RETURN-INBOUND-" + base.getEntryId());
                }
                if (Objects.isNull(base.getCooperationBy())) {
                    base.setCooperationBy(NumberConstants.LONG_ZERO);
                }
                // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
                if (!update(base, new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                        .eq(WmsSaleReturnEntry::getEntryId, base.getEntryId())
                        .eq(dbInspectionStatus != null, WmsSaleReturnEntry::getInspectionStatus, dbInspectionStatus)
                        .isNull(dbInspectionStatus == null, WmsSaleReturnEntry::getInspectionStatus))) {
                    throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                }
            }
            RecordTimeUtil.start("entry product update unit price...");
            // 与采购入库 submit 同口径：已有单据直接提交时也必须落产品行与仓位，
            // 否则只更新单头导致仓位不落库，审批触发组装 WMS 入库请求时报缺少目标仓位明细
            entryProductService.editProducts(products, entryBase.getEntryId());
            RecordTimeUtil.stop();
            RecordTimeUtil.start("entry submit process...");
            // 提交审核

            processOperation
                    // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                    .createProcess(getPcsSubmitParam(entryBase))
                    // 内置触发器 - 通过, 多个触发器add多次
                    .addTrigger(PcsHiTriggerEnum.AGREE, wmsAutoReturnEntryService::saleReturnEntryApprovedBusiness)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(WmsSaleReturnEntry::getFlowState)
                    // 启动流程
                    .start();
            RecordTimeUtil.stop();
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess();
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    private BaseResult<Object> checkSubmitEntry(WmsSaleReturnEntry base) {
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
        }
        if (Objects.equals(base.getFlowState(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(WmsErrorCode.NOT_SUBMITTED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 修改单据审核状态位审核驳回
     *
     * @param orderId 单据id
     * @return 任务执行是否成功
     */
    public PcsBizEventResult reject(Long orderId) {
        log.info("Modify the document review status bit review rejected, orderId:{}", orderId);
        update(new LambdaUpdateWrapper<WmsSaleReturnEntry>()
                .set(WmsSaleReturnEntry::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsSaleReturnEntry::getEntryId, orderId));
        return PcsBizEventResult.success();
    }

    private void checkProduct(List<WmsSaleReturnEntryProduct> products, Long warehouseId) {
        log.info("entry submit checkProduct,products:{}", products);
        if (products.stream().map(WmsSaleReturnEntryProduct::getWarehouseEntryCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(WmsErrorCode.ENTER_INVENTORY_TOTAL_COUNT_ZERO_ERROR);
        }
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                warehouse.getPositionManagement()) && products.stream().anyMatch(p ->
                Objects.nonNull(p.getWarehouseEntryCount())
                        && p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0
                        && CollUtil.isEmpty(p.getPositionSelList()))) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
        }
        products.forEach(p -> {
            List<WmsSaleReturnEntryPositionSel> freightSpaceList = p.getPositionSelList();
            if (CollUtil.isNotEmpty(freightSpaceList)) {
                BigDecimal count = freightSpaceList.stream().map(WmsSaleReturnEntryPositionSel::getCount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (Objects.nonNull(p.getWarehouseEntryCount()) && p.getWarehouseEntryCount().compareTo(count) != 0) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, p.getPdCode());
                }
            }
        });

    }

    /**
     * 设置业务类型
     *
     * @param records 页面返回数据
     */
    private void setBusinessTypeName(List<WmsSaleReturnEntryPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(r -> r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType())));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateProduct(WmsSaleReturnEntryProduct product) {
        entryProductService.editProduct(product);
        WmsSaleReturnEntry entryBase = baseMapper.selectById(product.getOrderId());
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(WmsErrorCode.E44474);
        }
        if (Objects.equals(entryBase.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(product.getOrderId());
            // 保存时 如果审核状态是驳回时  修改退货入库单单据状态为 未完成
            entryBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        entryBase.setWarehouseId(product.getWarehouseId());
        entryBase.setWarehouseName(product.getWarehouseName());
        entryBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        return BaseResult.ofSuccess(baseMapper.updateById(entryBase));
    }

    /**
     * @param reqVo 请求入参对象
     * @return 详情
     */

    public BaseResult<Page<WmsSaleReturnEntryPageVo>> getAppPage(WmsSaleReturnEntryReqVo reqVo) {
        log.info("entry query the order app page,reqVo:{}", reqVo);
        if (Objects.nonNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
        if (Objects.nonNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsSaleReturnEntryPageVo> page = baseMapper.getEntryAppList(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(page.getRecords())) {
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType()));
                r.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceBillType()));

            });
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<WmsSaleReturnEntry> manages = this.list(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .in(WmsSaleReturnEntry::getEntryId, ids));
        for (WmsSaleReturnEntry info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getEntryId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 通过上游单据id查询退货入库单
     *
     * @param sourceOrderIds 上游单据id集合
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<WmsSaleReturnEntry> getOrdersBySourceOrderId(Set<Long> sourceOrderIds) {
        return list(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .in(WmsSaleReturnEntry::getSourceBillId, sourceOrderIds)
                .in(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 通过采购订单id查询退货入库单
     *
     * @param purchaseIds 采购订单id
     * @return #{@return BizPurchaseOrderBase}
     */
    public List<WmsSaleReturnEntry> getOrdersByPurchaseId(List<Long> purchaseIds) {
        return list(new LambdaQueryWrapper<WmsSaleReturnEntry>()
                .in(WmsSaleReturnEntry::getSourceBillId, purchaseIds)
                .ne(WmsSaleReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .eq(WmsSaleReturnEntry::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                .eq(WmsSaleReturnEntry::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
    }


    /**
     * 获取提交流程参数
     *
     * @param entryBase 退货入库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsSaleReturnEntry entryBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(entryBase.getInstanceId());
        p.setFormId(entryBase.getEntryId());
        p.setFormCode(entryBase.getBillCode());
        p.setPreparedBy(entryBase.getPreparedBy());
        p.setPreparedName(entryBase.getPreparedName());
        p.setBillDate(entryBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        p.setBizFormData(entryBase);
        return p;
    }

    public List<BizSaleAfterTraceVo.ExcelInfo> getActualReturnsNumBySaleReturnIds(List<Long> returnIds) {
        return baseMapper.getActualReturnsNumBySaleReturnIds(returnIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatchCoordinator(WmsSaleReturnEntryBatchEditReqVo reqVo) {
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<WmsSaleReturnEntry> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(WmsErrorCode.E44478);
            }
            wrapper.in(WmsSaleReturnEntry::getEntryId, orderIds);
        } else {

            WmsSaleReturnEntryReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<WmsSaleReturnEntryPageVo> data = getPage(pageReqVo).getData();
            List<WmsSaleReturnEntryPageVo> records = data.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(WmsErrorCode.E44479);
            }
            wrapper.in(WmsSaleReturnEntry::getEntryId,
                    records.stream().map(WmsSaleReturnEntryPageVo::getEntryId).toList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.set(WmsSaleReturnEntry::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(WmsSaleReturnEntry::getUpdateTime, new Date());
        wrapper.eq(WmsSaleReturnEntry::getOrgId, user.getOrgId());
        wrapper.set(WmsSaleReturnEntry::getUpdateBy, user.getUserId());
        return BaseResult.ofSuccess(update(wrapper));
    }
}
