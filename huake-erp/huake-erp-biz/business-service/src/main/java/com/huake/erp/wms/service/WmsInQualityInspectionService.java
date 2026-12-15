package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.service.PmAutoOutsourcingEntryService;
import com.huake.erp.pm.service.PmAutoProductionEntryService;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.dao.WmsInQualityInspectionMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInQualityInspectionCycleEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.vo.req.WmsAppInQualityInspectionDetailReqVo;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionGenerateVo;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionReqVo;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.resp.WmsIbdPdVo;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionDetailRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionAppSearchVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionSearchVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 入库检验单(WmsInQualityInspection)表服务实现类
 *
 * @author sunxk
 * @since 2023-04-03
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.WSM_IN_INSPECTION})
public class WmsInQualityInspectionService extends ServiceImpl<WmsInQualityInspectionMapper, WmsInQualityInspection> implements IFileObjService {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysParamSettingService paramSettingService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    @Resource
    private WmsInQualityInspectionProductService inspectionProductService;

    @Resource
    private WmsBatchSwitchService batchSwitchService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private WmsAutoEntryService wmsAutoEntryService;
    @Resource
    private WmsAutoReturnEntryService wmsAutoReturnEntryService;
    @Resource
    private PmAutoProductionEntryService pmAutoProductionEntryService;
    @Resource
    private PmAutoOutsourcingEntryService pmAutoOutsourcingEntryService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsEntryBaseMapper entryBaseMapper;
    @Resource
    private WmsSaleReturnEntryMapper saleReturnEntryMapper;
    @Resource
    private PmOutsourcingEntryMapper outsourcingEntryMapper;
    @Resource
    private PmProductionEntryMapper productionEntryMapper;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;


    /**
     * 查询入库检验单详情
     *
     * @param inspectionId 主键
     * @return #{@link WmsInQualityInspectionVo}
     */
    public BaseResult<WmsInQualityInspectionVo> queryById(Long inspectionId) {
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection) || !Objects.equals(qualityInspection.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        List<WmsInQualityInspectionProductVo> products = getInspectionProductVos(qualityInspection, true, true);
        if (Objects.equals(qualityInspection.getInspectorId(), CommonConstants.SYSTEM_BY)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String creator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
            qualityInspection.setInspectorName(creator);
        }

        // 查询入库检验单关联的附件信息
        List<BizFileResp> sysFiles = fileRelatedSearchService.getFullFileByObjId(inspectionId);
        WmsInQualityInspectionVo vo = new WmsInQualityInspectionVo();
        vo.setInQualityInspection(qualityInspection);
        vo.setProducts(products);
        vo.setFiles(sysFiles);
        return BaseResult.ofSuccess(vo);
    }

    @NotNull
    private List<WmsInQualityInspectionProductVo> getInspectionProductVos(WmsInQualityInspection qualityInspection,
                                                                          Boolean searchPdImg,
                                                                          boolean applyBatchMode) {
        Long inspectionId = qualityInspection.getInspectionId();
        // 查询入库检验单关联的产品信息
        List<WmsInQualityInspectionProductVo> products =
                inspectionProductService.getProductByInspectionId(inspectionId);
        return formatInspectionProductVos(qualityInspection, searchPdImg, applyBatchMode, products);
    }

    /**
     * 补充来源产品展示字段，并按批次模式整理检验产品。
     *
     * @param qualityInspection 入库检验单
     * @param searchPdImg 是否查询产品图片
     * @param applyBatchMode 是否按当前批次模式聚合
     * @param products 真实检验产品行
     * @return 页面展示产品行
     */
    private List<WmsInQualityInspectionProductVo> formatInspectionProductVos(
            WmsInQualityInspection qualityInspection, Boolean searchPdImg, boolean applyBatchMode,
            List<WmsInQualityInspectionProductVo> products) {
        List<WmsIbdPdVo> orderRelProducts = inspectionProductService.getOrderRelProducts(
                qualityInspection.getSourceBillType(), qualityInspection.getSourceBillId());
        Map<String, WmsIbdPdVo> productRespVoMap = buildSourceProductMap(orderRelProducts);
        // 产品主图信息
        List<Long> pdIds = products.stream().map(WmsInQualityInspectionProductVo::getPdId).toList();
        Map<Long, String> pdMainImgPathMap;
        if (Boolean.TRUE.equals(searchPdImg)) {
            pdMainImgPathMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        } else {
            pdMainImgPathMap = new HashMap<>();
        }
        products.forEach(product -> {
            WmsIbdPdVo source = matchSourceProduct(product, productRespVoMap);
            if (Objects.nonNull(source)) {
                product.setPdNum(source.getOrderNum());
                product.setSkuPdCode(source.getSkuPdCode());
                product.setPdCnName(source.getPdCnName());
                product.setPdCode(source.getPdCode());
                product.setMeterUnitName(source.getMeterUnitName());
                product.setPdMainPath(pdMainImgPathMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
                product.setUnitPrice(source.getUnitPrice());
                product.setPdCnModel(source.getPdCnModel());
                product.setSpecsCnName(source.getSpecsCnName());
            }
        });

        List<WmsInQualityInspectionProductVo> ordered = products.stream()
                .sorted(Comparator.comparing(WmsInQualityInspectionProductVo::getId)).toList();
        if (applyBatchMode && !batchSwitchService.enabled()) {
            ordered = mergeInspectionProductsBySku(ordered);
        }
        return ordered.stream().sorted(Comparator.comparing(WmsInQualityInspectionProductVo::getInWarehouseType)).toList();
    }

    /**
     * 按产品和SKU汇总检验展示数据，保留组内最小行ID作为写入锚点。
     *
     * @param products 真实检验产品行
     * @return SKU汇总行
     */
    private List<WmsInQualityInspectionProductVo> mergeInspectionProductsBySku(
            List<WmsInQualityInspectionProductVo> products) {
        Map<String, List<WmsInQualityInspectionProductVo>> groups = products.stream()
                .sorted(Comparator.comparing(WmsInQualityInspectionProductVo::getId,
                        Comparator.nullsLast(Long::compareTo)))
                .collect(Collectors.groupingBy(this::inspectionSkuGroupKey,
                        LinkedHashMap::new, Collectors.toList()));
        List<WmsInQualityInspectionProductVo> result = new ArrayList<>(groups.size());
        for (List<WmsInQualityInspectionProductVo> group : groups.values()) {
            if (group.size() == 1) {
                result.add(group.get(0));
                continue;
            }
            WmsInQualityInspectionProductVo merged = new WmsInQualityInspectionProductVo();
            BeanUtils.copyProperties(group.get(0), merged);
            merged.setPdNum(sumInspectionField(group, WmsInQualityInspectionProductVo::getPdNum));
            merged.setInspectionNum(sumInspectionField(group, WmsInQualityInspectionProductVo::getInspectionNum));
            merged.setInspectionArriveNum(sumInspectionField(group, WmsInQualityInspectionProductVo::getInspectionArriveNum));
            merged.setQualifiedNum(sumInspectionField(group, WmsInQualityInspectionProductVo::getQualifiedNum));
            merged.setUnqualifiedNum(sumInspectionField(group, WmsInQualityInspectionProductVo::getUnqualifiedNum));
            BigDecimal inspectionNum = nvl(merged.getInspectionNum());
            merged.setQualifiedRate(inspectionNum.signum() == 0 ? BigDecimal.ZERO
                    : nvl(merged.getQualifiedNum()).divide(inspectionNum, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)));
            merged.setInspectionResult(aggregateInspectionResult(group));
            List<String> reasons = group.stream().map(WmsInQualityInspectionProductVo::getUnqualifiedReason)
                    .distinct().toList();
            merged.setUnqualifiedReason(reasons.size() == 1 ? reasons.get(0) : null);
            result.add(merged);
        }
        return result;
    }

    private BigDecimal sumInspectionField(List<WmsInQualityInspectionProductVo> products,
                                           Function<WmsInQualityInspectionProductVo, BigDecimal> getter) {
        List<BigDecimal> values = products.stream().map(getter).filter(Objects::nonNull).toList();
        return values.isEmpty() ? null : values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Integer aggregateInspectionResult(List<WmsInQualityInspectionProductVo> products) {
        boolean partial = products.stream().anyMatch(product -> Objects.equals(
                product.getInspectionResult(), WmsInspectionResultEnum.PART_QUALIFIED.getValue()));
        boolean failed = products.stream().anyMatch(product -> Objects.equals(
                product.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue()));
        boolean passed = products.stream().anyMatch(product -> Objects.equals(
                product.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue()));
        if (partial || failed && passed) {
            return WmsInspectionResultEnum.PART_QUALIFIED.getValue();
        }
        if (failed) {
            return WmsInspectionResultEnum.UN_QUALIFIED.getValue();
        }
        return passed ? WmsInspectionResultEnum.ALL_QUALIFIED.getValue()
                : WmsInspectionResultEnum.UN_INSPECTION.getValue();
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 来源产品行定位键：来源产品行 id，与检验产品行的 sourceEntryProductId 对应
     *
     * @param sourceEntryProductId 来源产品行 id
     * @return 定位键
     */
    private String buildSourceKey(Long sourceEntryProductId) {
        return "S" + sourceEntryProductId;
    }

    /**
     * 历史数据回退组合键：产品 + SKU
     *
     * @param pdId    产品 id
     * @param skuPdId SKU id
     * @return 组合键
     */
    private String buildLegacyKey(Long pdId, Long skuPdId) {
        return "P" + pdId + "_" + skuPdId;
    }

    /**
     * 缺少产品或SKU身份的历史行按真实行隔离，不参与SKU合并。
     *
     * @param product 检验产品行
     * @return SKU分组键或真实行键
     */
    private String inspectionSkuGroupKey(WmsInQualityInspectionProduct product) {
        if (!JHLongUtil.isNotNullOrZero(product.getPdId())
                || !JHLongUtil.isNotNullOrZero(product.getSkuPdId())) {
            return "I" + product.getId();
        }
        return buildLegacyKey(product.getPdId(), product.getSkuPdId());
    }

    /**
     * 检验产品行优先按自身主键定位；仅历史未持久化主键时回退来源行或产品SKU。
     *
     * @param product 检验产品行
     * @return 定位键
     */
    private String buildInspectionProductKey(WmsInQualityInspectionProduct product) {
        if (JHLongUtil.isNotNullOrZero(product.getId())) {
            return "I" + product.getId();
        }
        if (JHLongUtil.isNotNullOrZero(product.getSourceEntryProductId())) {
            return buildSourceKey(product.getSourceEntryProductId());
        }
        return buildLegacyKey(product.getPdId(), product.getSkuPdId());
    }

    /**
     * 按检验产品行主键建立服务端索引，避免同SKU真实行互相覆盖。
     *
     * @param products 检验产品真实行
     * @return 检验产品行索引
     */
    private Map<String, WmsInQualityInspectionProductVo> buildInspectionProductMap(
            List<WmsInQualityInspectionProductVo> products) {
        return products.stream().collect(Collectors.toMap(this::buildInspectionProductKey, Function.identity()));
    }

    /**
     * 来源产品定位表：主键为来源产品行 id，并为历史检验行保留产品 + SKU 组合回退键；
     * 同产品 + SKU 存在多行（同SKU多批次来源）时组合键无法唯一定位，标记为 null
     *
     * @param sources 来源单据产品行
     * @return 来源产品定位表
     */
    private Map<String, WmsIbdPdVo> buildSourceProductMap(List<WmsIbdPdVo> sources) {
        Map<String, WmsIbdPdVo> sourceMap = new HashMap<>();
        for (WmsIbdPdVo source : sources) {
            if (JHLongUtil.isNotNullOrZero(source.getId())) {
                sourceMap.put(buildSourceKey(source.getId()), source);
            }
            String legacyKey = buildLegacyKey(source.getPdId(), source.getSkuPdId());
            if (sourceMap.containsKey(legacyKey)) {
                // 同产品 + SKU 多行，组合回退键无法唯一定位
                sourceMap.put(legacyKey, null);
            } else {
                sourceMap.put(legacyKey, source);
            }
        }
        return sourceMap;
    }

    /**
     * 按检验产品行定位来源产品行：优先来源产品行 id；历史数据回退产品 + SKU 组合键
     *
     * @param product          检验产品行
     * @param sourceProductMap 来源产品定位表
     * @return 来源产品行；定位不到或组合键冲突时返回 null
     */
    private WmsIbdPdVo matchSourceProduct(WmsInQualityInspectionProduct product, Map<String, WmsIbdPdVo> sourceProductMap) {
        if (JHLongUtil.isNotNullOrZero(product.getSourceEntryProductId())) {
            return sourceProductMap.get(buildSourceKey(product.getSourceEntryProductId()));
        }
        String legacyKey = buildLegacyKey(product.getPdId(), product.getSkuPdId());
        return sourceProductMap.containsKey(legacyKey) ? sourceProductMap.get(legacyKey) : null;
    }

    /**
     * 保存/提交场景的来源产品定位：定位不到或同产品 + SKU 多行冲突时直接抛错
     *
     * @param product          检验产品行
     * @param sourceProductMap 来源产品定位表
     * @return 来源产品行
     */
    private WmsIbdPdVo matchSourceProductForUpdate(WmsInQualityInspectionProduct product,
                                                   Map<String, WmsIbdPdVo> sourceProductMap) {
        WmsIbdPdVo source = matchSourceProduct(product, sourceProductMap);
        if (Objects.isNull(source)) {
            if (!JHLongUtil.isNotNullOrZero(product.getSourceEntryProductId())
                    && sourceProductMap.containsKey(buildLegacyKey(product.getPdId(), product.getSkuPdId()))) {
                // 组合回退键命中多行（同SKU多批次来源），无法按产品唯一定位
                throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS, product.getPdCnName());
            }
            throw new ServiceException(WmsErrorCode.E44401, product.getPdCnName());
        }
        return source;
    }

    /**
     * 保存/提交场景的检验产品行定位：前端提交行优先按来源产品行 id 匹配，未携带时回退产品 + SKU 组合键
     *
     * @param inspectionProductVoMap 已生成的检验产品行定位表
     * @param reqProduct             前端提交的检验产品行
     * @return 已生成的检验产品行
     */
    private WmsInQualityInspectionProductVo matchInspectionProduct(Map<String, WmsInQualityInspectionProductVo> inspectionProductVoMap,
                                                                   WmsInQualityInspectionProductVo reqProduct) {
        WmsInQualityInspectionProductVo product = null;
        if (JHLongUtil.isNotNullOrZero(reqProduct.getId())) {
            product = inspectionProductVoMap.get("I" + reqProduct.getId());
        } else if (JHLongUtil.isNotNullOrZero(reqProduct.getSourceEntryProductId())) {
            product = inspectionProductVoMap.values().stream()
                    .filter(row -> Objects.equals(row.getSourceEntryProductId(), reqProduct.getSourceEntryProductId()))
                    .findFirst().orElse(null);
        } else {
            List<WmsInQualityInspectionProductVo> matches = inspectionProductVoMap.values().stream()
                    .filter(row -> Objects.equals(row.getPdId(), reqProduct.getPdId())
                            && Objects.equals(row.getSkuPdId(), reqProduct.getSkuPdId())).toList();
            if (matches.size() > 1) {
                throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS,
                        reqProduct.getPdCnName());
            }
            product = matches.stream().findFirst().orElse(null);
        }
        if (Objects.isNull(product)
                || JHLongUtil.isNotNullOrZero(reqProduct.getInspectionId())
                && !Objects.equals(product.getInspectionId(), reqProduct.getInspectionId())
                || JHLongUtil.isNotNullOrZero(reqProduct.getSourceEntryProductId())
                && !Objects.equals(product.getSourceEntryProductId(), reqProduct.getSourceEntryProductId())
                || JHLongUtil.isNotNullOrZero(reqProduct.getPdId())
                && !Objects.equals(product.getPdId(), reqProduct.getPdId())
                || JHLongUtil.isNotNullOrZero(reqProduct.getSkuPdId())
                && !Objects.equals(product.getSkuPdId(), reqProduct.getSkuPdId())) {
            throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS,
                    reqProduct.getPdCnName());
        }
        return product;
    }


    /**
     * 查询入库检验单产品分页列表
     *
     * @param inspectionId 主键
     * @param pageVO       页码
     * @return 产品分页列表
     */
    public BaseResult<Page<WmsInQualityInspectionProductVo>> getInspectionProductPage(Long inspectionId, PageVO pageVO) {
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection)) {
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        Page<WmsInQualityInspectionProductVo> page =
                new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        if (batchSwitchService.enabled()) {
            page = inspectionProductService.pageProductsByInspectionId(page, inspectionId);
            page.setRecords(formatInspectionProductVos(qualityInspection, true, false, page.getRecords()));
            return BaseResult.ofSuccess(page);
        }
        page = inspectionProductService.pageSkuGroupsByInspectionId(page, inspectionId);
        List<WmsInQualityInspectionProductVo> sourceRows =
                inspectionProductService.getProductsBySkuGroups(inspectionId, page.getRecords());
        List<WmsInQualityInspectionProductVo> products = formatInspectionProductVos(
                qualityInspection, true, false, sourceRows);
        page.setRecords(mergeInspectionProductsBySku(products));
        return BaseResult.ofSuccess(page);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsInQualityInspection>> getPage(WmsInQualityInspectionSearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        Page<WmsInQualityInspection> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        Page<WmsInQualityInspection> inspectionList = baseMapper.getInspectionList(page, searchVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String creator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        inspectionList.getRecords().forEach(inspection -> {
            if (Objects.equals(inspection.getInspectorId(), CommonConstants.SYSTEM_BY)) {
                inspection.setInspectorName(creator);
            }
        });
        return BaseResult.ofSuccess(inspectionList);
    }


    /**
     * 生成入库检验单
     *
     * @param generateVo 生成入库检验单参数
     * @return #{@link BaseResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsEntryBase.class, ids = "#generateVo.sourceBillId", statusColumn = "bill_status")
    public BaseResult<Boolean> generateInQualityInspection(WmsInQualityInspectionGenerateVo generateVo) {
        log.info("generateInQualityInspection request param is {}", generateVo);
        // 校验入库检验单参数 判断系统参数设置是否开启入库检验单
        validParam(generateVo);
        // 初始化入库检验单
        Integer firstInspectionValue = WmsInQualityInspectionCycleEnum.FIRST_INSPECTION.getValue();
        Long inspectionId = initQualityInspection(generateVo, firstInspectionValue);
        // 查询源单据关联的产品信息
        Integer sourceBillType = generateVo.getSourceBillType();
        Long sourceBillId = generateVo.getSourceBillId();
        List<WmsIbdPdVo> orderProducts =
                inspectionProductService.getOrderRelProducts(sourceBillType, sourceBillId);
        // 保存入库检验单和产品关联信息
        initInQualityInspectionPrd(orderProducts, inspectionId, generateVo);
        return BaseResult.ofSuccess();
    }


    /**
     * 保存入库检验单和产品关联信息
     *
     * @param products     关联产品
     * @param inspectionId 入库检验单id
     * @param generateVo   入库检验单生成参数
     */
    private void initInQualityInspectionPrd(List<WmsIbdPdVo> products,
                                            Long inspectionId,
                                            WmsInQualityInspectionGenerateVo generateVo) {
        // 查询产品档案库存信息
        List<Long> pdIds = products.stream().map(WmsIbdPdVo::getPdId).toList();
        Map<Long, PdInfoInventory> inventoryMap = getPdInventoryMap(pdIds);

        // 组装入库检验单和产品关系
        List<WmsInQualityInspectionProduct> inspectionProducts = Lists.newArrayList();
        for (WmsIbdPdVo pd : products) {
            PdInfoInventory pdInfoInventory = inventoryMap.get(pd.getPdId());
            if (Objects.isNull(pdInfoInventory)) {
                log.error("initInQualityInspectionPrd product inventory{} is null", pd);
                continue;
            }
            WmsInQualityInspectionProduct product = new WmsInQualityInspectionProduct();
            product.setInspectionId(inspectionId);
            product.setPdId(pd.getPdId());
            product.setSkuPdId(pd.getSkuPdId());
            product.setSourceEntryProductId(pd.getId());
            product.setSpuSnapshotId(pd.getSpuSnapshotId());
            product.setSkuSnapshotId(pd.getSkuSnapshotId());
            product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            // 入库检验方式
            Integer inWarehouseType = pdInfoInventory.getInWarehouseType();
            //赠品入库的抽检改为全检
            if (Objects.equals(generateVo.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                    && Objects.equals(WmsInspectionTypeEnum.PART_INSPECTION.getValue(), inWarehouseType)) {
                inWarehouseType = WmsInspectionTypeEnum.ALL_INSPECTION.getValue();
            }
            //销售退货入库的全改为全检
            if (Objects.equals(generateVo.getEntrySourceType(), BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())) {
                inWarehouseType = WmsInspectionTypeEnum.ALL_INSPECTION.getValue();
            }
            // 如果产品未设置入库检验方式，则默认为免检，如果不设置，在查询详情时按照检验方式排序报错
            if (Objects.isNull(inWarehouseType)) {
                inWarehouseType = WmsInspectionTypeEnum.FREE_INSPECTION.getValue();
            }
            product.setInWarehouseType(inWarehouseType);
            // 入库检验比例
            product.setInWarehouseProportion(pdInfoInventory.getInWarehouseProportion());
            if (Objects.equals(WmsInspectionTypeEnum.ALL_INSPECTION.getValue(), inWarehouseType)) {
                product.setInWarehouseProportion(NumberConstants.DECIMAL_ONE_HUNDRED);
            }
            // 需要检验的产品数量
            BigDecimal sourcePdNum = pd.getArrivalCount();
            product.setInspectionNum(sourcePdNum);
            product.setInspectionArriveNum(sourcePdNum);
            if (WmsInspectionTypeEnum.ALL_INSPECTION.getValue().equals(inWarehouseType)
                    || WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(inWarehouseType)) {
                // 抽检 检验数量 = 源单数量 * 抽检比例
                if (WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(inWarehouseType)) {
                    BigDecimal inspectionNum = pd.getArrivalCount().multiply(pdInfoInventory.getInWarehouseProportion())
                            .divide(new BigDecimal(NumberConstants.ONE_HUNDRED), NumberConstants.SEVEN, RoundingMode.DOWN);
                    product.setInspectionNum(inspectionNum);
                }
            } else if (WmsInspectionTypeEnum.FREE_INSPECTION.getValue().equals(inWarehouseType)) {
                // 免检 合格数量= 采购订单的数量 不合格数量为0
                product.setQualifiedNum(sourcePdNum);
                product.setUnqualifiedNum(BigDecimal.ZERO);
                product.setQualifiedRate(BigDecimal.TEN.multiply(BigDecimal.TEN));
            }
            inspectionProducts.add(product);
        }
        if (CollUtil.isNotEmpty(inspectionProducts)) {
            // 保存入库检验单和产品关联信息
            inspectionProductService.saveBatch(inspectionProducts);
        }
    }


    /**
     * 查询产品档案入库检验设置信息
     *
     * @param pdIds 产品ids
     * @return #{@link PdInfoInventory}
     */
    private Map<Long, PdInfoInventory> getPdInventoryMap(List<Long> pdIds) {
        List<PdInfoInventory> inventoryByPdIds = pdInfoInventoryService.getInventoryByPdIds(pdIds);
        return inventoryByPdIds.stream().collect(Collectors.toMap(PdInfoInventory::getPdId, Function.identity()));
    }


    /**
     * 初始化入库检验单
     *
     * @param generateVo 入库检验单参数
     * @return inspectionId
     */
    @Transactional(rollbackFor = Exception.class)
    public Long initQualityInspection(WmsInQualityInspectionGenerateVo generateVo, Integer inspectionType) {
        Integer sourceBillType = generateVo.getSourceBillType();
        Long sourceBillId = generateVo.getSourceBillId();
        SecurityUserInfo user = SecurityUtil.getUser();
        WmsInQualityInspection qualityInspection = new WmsInQualityInspection();
        qualityInspection.setInspectionId(IdWorker.getId());
        qualityInspection.setInspectionCode(codeRuleBillService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.IN_QUALITY_INSPECTION,
                        BizSourceBillTypeEnum.IN_QUALITY_INSPECTION, qualityInspection.getInspectionId(),
                        qualityInspection.getInspectionCode(), user.getOrgId(), user.getTenantId())));
        qualityInspection.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        qualityInspection.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        qualityInspection.setInspectionType(inspectionType);
        qualityInspection.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
        qualityInspection.setSourceBillId(sourceBillId);
        qualityInspection.setSourceBillCode(generateVo.getSourceBillCode());
        qualityInspection.setSourceBillType(sourceBillType);
        qualityInspection.setSourceBillUserName(generateVo.getSourceBillUserName());
        qualityInspection.setSourceBillUserId(generateVo.getSourceBillUserId());
        qualityInspection.setOrgId(user.getOrgId());
        // 自动生成的入库检验单 创建人为 系统制单
        Locale locale = UserLocaleContextHolder.getLocale();
        qualityInspection.setInspectorName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        qualityInspection.setInspectorId(CommonConstants.SYSTEM_BY);
        int insert = baseMapper.insert(qualityInspection);
        if (insert < 1) {
            throw new ServiceException(WmsErrorCode.IN_QUALITY_INSPECTION_GENERATE_ERROR);
        }
        orderTraceService.insert(BizSourceBillTypeEnum.IN_QUALITY_INSPECTION, qualityInspection.getInspectionId(),
                qualityInspection.getInspectionCode(), qualityInspection.getSourceBillId());

        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(qualityInspection.getInspectionId(), qualityInspection.getInspectionCode(), generateVo.getWmsOrderRemark());
        return qualityInspection.getInspectionId();
    }


    /**
     * 校验生成入库检验单参数是否正确  校验系统参数入库检验单是否开启
     *
     * @param generateVo 生成入库检验单参数
     */
    private void validParam(WmsInQualityInspectionGenerateVo generateVo) {
        // 校验入参是否有误
        if (ObjectUtil.hasEmpty(generateVo.getSourceBillId(), generateVo.getSourceBillType(),
                generateVo.getSourceBillCode(), generateVo.getSourceBillUserName())) {
            log.error("generate InQuality inspection request param is error {}", generateVo);
            throw new ServiceException(WmsErrorCode.E44397);
        }
    }


    /**
     * 修改入库检验单 更新单据状态为执行中
     *
     * @param inspectionId    入库检验单id
     * @param inspectionReqVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> updateInQualityInspection(Long inspectionId, boolean isSubmit,
                                                        WmsInQualityInspectionReqVo inspectionReqVo) {

        checkPd(inspectionReqVo.getProducts());
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection)) {
            log.error("updateInQualityInspection inspectionId={}", inspectionId);
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        BizOrderLockService.verifyLock(inspectionId, qualityInspection.getCreateBy(),
                BizSourceBillTypeEnum.IN_QUALITY_INSPECTION);

        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation.checkProcessStatusIsCanBeEdit(inspectionId);
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }

        // 校验产品信息
        List<WmsInQualityInspectionProduct> inspectionProducts = this.dealProducts(inspectionReqVo,
                qualityInspection, isSubmit);
        inspectionProductService.updateBatchById(inspectionProducts);

        SecurityUserInfo user = SecurityUtil.getUser();
        // 入库检验可修改字段  orderRemarks printTemplateId
        qualityInspection.setOrderRemarks(inspectionReqVo.getOrderRemarks());
        qualityInspection.setInspectorId(user.getUserId());
        qualityInspection.setInspectorName(user.getRealName());
        // 表单提交时关联流程id
        qualityInspection.setInstanceId(inspectionReqVo.getInstanceId());
        // 更新入库检验结果
        setInspectionResult(qualityInspection, inspectionProducts);

        updateBillStatus(inspectionId, isSubmit, qualityInspection);
        baseMapper.updateById(qualityInspection);
        // 入库检验单附件处理
        sysFileService.updateFileRelated(inspectionReqVo.getFileReq(), inspectionId);
        return BaseResult.ofSuccess();
    }

    private void checkPd(List<WmsInQualityInspectionProductVo> products) {
        products.forEach(p -> {
            if (p == null || p.getInspectionNum() == null || p.getInspectionArriveNum() == null
                    || p.getQualifiedNum() == null || p.getUnqualifiedNum() == null
                    || p.getQualifiedNum().signum() < 0 || p.getUnqualifiedNum().signum() < 0) {
                throw new ServiceException(WmsErrorCode.E44404, p == null ? StringUtils.EMPTY : p.getPdCode());
            }
            if (Objects.equals(p.getInWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())
                    && p.getInspectionArriveNum().compareTo(p.getInspectionNum()) > 0) {
                throw new ServiceException(WmsErrorCode.E44398, p.getPdCode());
            }
            if (p.getInspectionArriveNum().compareTo(p.getInspectionNum()) < 0) {
                throw new ServiceException(WmsErrorCode.E44399, p.getPdCode());
            }
            if (p.getQualifiedNum().add(p.getUnqualifiedNum()).compareTo(p.getInspectionNum()) != 0
                    && CharSequenceUtil.isBlank(p.getUnqualifiedReason())) {
                throw new ServiceException(WmsErrorCode.E44400, p.getPdCode());
            }
        });
    }

    private void updateBillStatus(Long inspectionId, boolean isSubmit, WmsInQualityInspection qualityInspection) {
        // 审核驳回状态下 流程状态改为未提交
        boolean isRejected = false;
        Integer approvalStatus = qualityInspection.getApprovalStatus();
        if (Objects.equals(approvalStatus, PcsFlowStateEnum.REJECTED.getCode())) {
            isRejected = true;
            processOperation.disable(inspectionId);
        }
        if (Objects.equals(isSubmit, Boolean.TRUE)) {
            // 提交时更新单据状态为执行中 保存时不更新单据状态
            qualityInspection.setInspectionStatus(BizOrderStatusEnum.EXECUTE.getValue());
        } else {
            // 保存时 如果审核状态是驳回时  修改入库检验单单据状态为 未完成
            if (Boolean.TRUE.equals(isRejected)) {
                // 提交时更新单据状态为执行中 保存时不更新单据状态
                qualityInspection.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            }
        }
    }


    /**
     * 更新入库检验单检验结果
     *
     * @param qualityInspection  更新入库检验单
     * @param inspectionProducts 检验产品结果信息
     */
    private static void setInspectionResult(WmsInQualityInspection qualityInspection,
                                            List<WmsInQualityInspectionProduct> inspectionProducts) {

        Map<Integer, List<WmsInQualityInspectionProduct>> inspectResultMap =
                inspectionProducts.stream().collect(
                        Collectors.groupingBy(WmsInQualityInspectionProduct::getInspectionResult));

        // 是否包含部分合格 包含部分合格 该检验单检验结果就是 部分合格
        boolean containPartQualified = inspectResultMap.containsKey(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
        if (containPartQualified) {
            qualityInspection.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
            return;
        }
        // 是否包含不合格
        if (inspectResultMap.containsKey(WmsInspectionResultEnum.UN_QUALIFIED.getValue())) {
            // 是否包含合格
            if (inspectResultMap.containsKey(WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
                qualityInspection.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
                return;
            }
            qualityInspection.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
            return;
        }
        // 是否包含全部合格
        if (inspectResultMap.containsKey(WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
            qualityInspection.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
        }
    }

    /**
     * 保存|提交 处理入库检验单产品信息
     *
     * @param inspectionReqVo   入库检验单入参信息
     * @param qualityInspection 入库检验单
     * @param isSubmit          是否提交
     * @return #{@link WmsInQualityInspectionProduct}
     */
    @NotNull
    private List<WmsInQualityInspectionProduct> dealProducts(WmsInQualityInspectionReqVo inspectionReqVo,
                                                             WmsInQualityInspection qualityInspection, boolean isSubmit) {

        Integer sourceBillType = qualityInspection.getSourceBillType();
        Long sourceBillId = qualityInspection.getSourceBillId();
        // 查询入库检验单关联的产品信息
        List<WmsInQualityInspectionProductVo> products =
                inspectionProductService.getProductByInspectionId(qualityInspection.getInspectionId());
        // 检验产品行按来源产品行定位：同SKU多批次退货入库会生成多条相同pdId的检验行，不能用pdId做键
        Map<String, WmsInQualityInspectionProductVo> inspectionProductVoMap = buildInspectionProductMap(products);


        // 查询源单据关联的产品信息
        List<WmsIbdPdVo> orderRelProducts =
                inspectionProductService.getOrderRelProducts(sourceBillType, sourceBillId);
        Map<String, WmsIbdPdVo> orderRelProductsMap = buildSourceProductMap(orderRelProducts);

        List<WmsInQualityInspectionProductVo> reqVoProducts = expandInspectionRequests(
                inspectionReqVo.getProducts(), inspectionProductVoMap, isSubmit);
        // 校验产品检验是否有效
        validProduct(reqVoProducts, inspectionProductVoMap, orderRelProductsMap, isSubmit);
        // 组装入库检验单产品信息
        return buildSaveProducts(inspectionProductVoMap, reqVoProducts, isSubmit);
    }

    private List<WmsInQualityInspectionProductVo> expandInspectionRequests(
            List<WmsInQualityInspectionProductVo> requests,
            Map<String, WmsInQualityInspectionProductVo> existingById,
            boolean isSubmit) {
        if (CollUtil.isEmpty(requests)) {
            return requests;
        }
        Map<String, List<WmsInQualityInspectionProductVo>> rowsBySku = existingById.values().stream()
                .sorted(Comparator.comparing(WmsInQualityInspectionProductVo::getId,
                        Comparator.nullsLast(Long::compareTo)))
                .collect(Collectors.groupingBy(this::inspectionSkuGroupKey,
                        LinkedHashMap::new, Collectors.toList()));
        boolean batchEnabled = batchSwitchService.enabled();
        List<WmsInQualityInspectionProductVo> expanded = new ArrayList<>();
        Set<String> processed = new HashSet<>();
        for (WmsInQualityInspectionProductVo request : requests) {
            WmsInQualityInspectionProductVo source = matchInspectionProduct(existingById, request);
            String rowKey = "I" + source.getId();
            String skuKey = inspectionSkuGroupKey(source);
            if (!processed.add(batchEnabled ? rowKey : skuKey)) {
                throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS,
                        request.getPdCnName());
            }
            List<WmsInQualityInspectionProductVo> rows = rowsBySku.get(skuKey);
            if (batchEnabled) {
                if (!isSubmit && request.getQualifiedNum() == null && request.getUnqualifiedNum() == null) {
                    expanded.add(request);
                } else {
                    expanded.add(sourceInspectionRequest(request, source,
                            request.getQualifiedNum() == null ? source.getQualifiedNum() : request.getQualifiedNum(),
                            request.getUnqualifiedNum() == null ? source.getUnqualifiedNum() : request.getUnqualifiedNum(),
                            request.getInspectionNum()));
                }
                continue;
            }
            if (rows == null) {
                throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS,
                        request.getPdCnName());
            }
            expanded.addAll(splitInspectionRequest(request, rows, isSubmit));
        }
        return expanded;
    }

    private List<WmsInQualityInspectionProductVo> splitInspectionRequest(
            WmsInQualityInspectionProductVo request, List<WmsInQualityInspectionProductVo> rows, boolean isSubmit) {
        if (request.getQualifiedNum() == null && request.getUnqualifiedNum() == null && !isSubmit) {
            return rows.stream().map(row -> sourceInspectionRequest(request, row, null, null,
                    row.getInspectionNum())).toList();
        }
        BigDecimal existingQualified = rows.stream()
                .map(WmsInQualityInspectionProductVo::getQualifiedNum).map(this::nvl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal existingUnqualified = rows.stream()
                .map(WmsInQualityInspectionProductVo::getUnqualifiedNum).map(this::nvl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal qualifiedRemaining = request.getQualifiedNum() == null
                ? existingQualified : request.getQualifiedNum();
        BigDecimal unqualifiedRemaining = request.getUnqualifiedNum() == null
                ? existingUnqualified : request.getUnqualifiedNum();
        if (qualifiedRemaining.signum() < 0 || unqualifiedRemaining.signum() < 0) {
            throw new ServiceException(WmsErrorCode.E44404, request.getPdCnName());
        }
        boolean inspectionTypeChanged = request.getInWarehouseType() != null
                && !Objects.equals(request.getInWarehouseType(), rows.get(0).getInWarehouseType());
        BigDecimal existingInspectionNum = rows.stream()
                .map(WmsInQualityInspectionProductVo::getInspectionNum).map(this::nvl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!inspectionTypeChanged && request.getInspectionNum() != null
                && request.getInspectionNum().compareTo(existingInspectionNum) != 0) {
            throw new ServiceException(WmsErrorCode.E44404, request.getPdCnName());
        }
        boolean hasStoredResults = rows.stream().allMatch(row -> row.getQualifiedNum() != null
                && row.getUnqualifiedNum() != null);
        if (!inspectionTypeChanged && hasStoredResults
                && qualifiedRemaining.compareTo(existingQualified) == 0
                && unqualifiedRemaining.compareTo(existingUnqualified) == 0) {
            return rows.stream().map(row -> {
                WmsInQualityInspectionProductVo update = sourceInspectionRequest(request, row,
                        row.getQualifiedNum(), row.getUnqualifiedNum(), row.getInspectionNum());
                update.setInWarehouseType(row.getInWarehouseType());
                update.setInWarehouseProportion(row.getInWarehouseProportion());
                return update;
            }).toList();
        }
        BigDecimal requestedInspectionNum = request.getInspectionNum();
        List<BigDecimal> inspectionParts;
        if (inspectionTypeChanged) {
            inspectionParts = splitInspectionQuantity(rows, request, requestedInspectionNum);
        } else {
            inspectionParts = rows.stream().map(WmsInQualityInspectionProductVo::getInspectionNum).toList();
        }
        BigDecimal remaining = qualifiedRemaining.add(unqualifiedRemaining);
        BigDecimal totalCapacity = inspectionParts.stream().map(this::nvl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (remaining.compareTo(totalCapacity) > 0) {
            throw new ServiceException(WmsErrorCode.E44404, request.getPdCnName());
        }
        List<WmsInQualityInspectionProductVo> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            WmsInQualityInspectionProductVo row = rows.get(i);
            BigDecimal capacity = nvl(inspectionParts.get(i));
            BigDecimal total = remaining.min(capacity);
            BigDecimal qualified = qualifiedRemaining.min(total);
            BigDecimal unqualified = total.subtract(qualified);
            WmsInQualityInspectionProductVo update = sourceInspectionRequest(
                    request, row, qualified, unqualified, inspectionParts.get(i));
            if (!inspectionTypeChanged) {
                update.setInWarehouseType(row.getInWarehouseType());
                update.setInWarehouseProportion(row.getInWarehouseProportion());
            }
            result.add(update);
            remaining = remaining.subtract(total);
            qualifiedRemaining = qualifiedRemaining.subtract(qualified);
            unqualifiedRemaining = unqualifiedRemaining.subtract(unqualified);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(WmsErrorCode.IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS,
                    request.getPdCnName());
        }
        return result;
    }

    private List<BigDecimal> splitInspectionQuantity(List<WmsInQualityInspectionProductVo> rows,
                                                     WmsInQualityInspectionProductVo request,
                                                     BigDecimal requestedInspectionNum) {
        List<BigDecimal> result = new ArrayList<>(rows.size());
        BigDecimal remaining = requestedInspectionNum;
        if (remaining == null || remaining.signum() < 0) {
            throw new ServiceException(WmsErrorCode.E44404, request.getPdCnName());
        }
        Integer inspectionType = request.getInWarehouseType();
        for (int i = 0; i < rows.size(); i++) {
            WmsInQualityInspectionProductVo row = rows.get(i);
            BigDecimal arrival = nvl(row.getInspectionArriveNum());
            BigDecimal proportion = request.getInWarehouseProportion() == null
                    ? nvl(row.getInWarehouseProportion()) : request.getInWarehouseProportion();
            BigDecimal inspectionNum = WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(inspectionType)
                    ? arrival.multiply(proportion)
                    .divide(new BigDecimal(NumberConstants.ONE_HUNDRED), NumberConstants.SEVEN, RoundingMode.DOWN)
                    : arrival;
            result.add(inspectionNum);
            remaining = remaining.subtract(inspectionNum);
        }
        if (remaining.signum() != 0) {
            throw new ServiceException(WmsErrorCode.E44404, rows.get(0).getPdCnName());
        }
        return result;
    }

    private WmsInQualityInspectionProductVo sourceInspectionRequest(
            WmsInQualityInspectionProductVo request, WmsInQualityInspectionProductVo source,
            BigDecimal qualified, BigDecimal unqualified, BigDecimal inspectionNum) {
        WmsInQualityInspectionProductVo result = new WmsInQualityInspectionProductVo();
        BeanUtils.copyProperties(source, result);
        BeanUtil.copyProperties(request, result, CopyOptions.create().ignoreNullValue());
        result.setId(source.getId());
        result.setInspectionId(source.getInspectionId());
        result.setSourceEntryProductId(source.getSourceEntryProductId());
        result.setPdId(source.getPdId());
        result.setSkuPdId(source.getSkuPdId());
        result.setSpuSnapshotId(source.getSpuSnapshotId());
        result.setSkuSnapshotId(source.getSkuSnapshotId());
        if (inspectionNum != null) {
            result.setInspectionNum(inspectionNum);
        }
        result.setInspectionArriveNum(source.getInspectionArriveNum());
        result.setQualifiedNum(qualified);
        result.setUnqualifiedNum(unqualified);
        if (request.getUnqualifiedReason() == null) {
            result.setUnqualifiedReason(source.getUnqualifiedReason());
        }
        return result;
    }

    /**
     * 组装入库检验单产品信息
     *
     * @param inspectionProductVoMap 入库检验单关联的产品信息
     * @param reqVoProducts          前端传入的入库检验信息
     * @param isSubmit
     * @return #{@link WmsInQualityInspectionProduct}
     */
    private List<WmsInQualityInspectionProduct> buildSaveProducts(
            Map<String, WmsInQualityInspectionProductVo> inspectionProductVoMap,
            List<WmsInQualityInspectionProductVo> reqVoProducts, boolean isSubmit) {
        // 组装产品检验入库信息
        List<WmsInQualityInspectionProduct> updateList = Lists.newArrayList();
        for (WmsInQualityInspectionProductVo reqProduct : reqVoProducts) {
            WmsInQualityInspectionProductVo productVo = matchInspectionProduct(inspectionProductVoMap, reqProduct);
            CopyOptions copyOptions = new CopyOptions();
            copyOptions.ignoreNullValue();
            BeanUtil.copyProperties(reqProduct, productVo, copyOptions);

            BigDecimal unqualifiedNum = reqProduct.getUnqualifiedNum();
            BigDecimal qualifiedNum = reqProduct.getQualifiedNum();
            Integer inWarehouseType = reqProduct.getInWarehouseType();
            if (!isSubmit && Objects.isNull(reqProduct.getUnqualifiedNum()) && Objects.isNull(reqProduct.getQualifiedNum())) {
                continue;
            }
            unqualifiedNum = unqualifiedNum == null ? productVo.getUnqualifiedNum() : unqualifiedNum;
            qualifiedNum = qualifiedNum == null ? productVo.getQualifiedNum() : qualifiedNum;
            if (unqualifiedNum == null || qualifiedNum == null || productVo.getInspectionNum() == null) {
                throw new ServiceException(WmsErrorCode.E44404, productVo.getPdCnName());
            }
            inWarehouseType = inWarehouseType == null ? productVo.getInWarehouseType() : inWarehouseType;
            // 计算合格率
            if (BigDecimal.ZERO.compareTo(productVo.getInspectionNum()) == 0) {
                productVo.setQualifiedRate(BigDecimal.ZERO);
            } else {
                BigDecimal qualifiedRate = qualifiedNum
                        .divide(productVo.getInspectionNum(), NumberConstants.FOUR, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED));
                productVo.setQualifiedRate(qualifiedRate);
            }

            // 全检|抽检 合格率 = 合格数量/订单产品数量
            if (WmsInspectionTypeEnum.ALL_INSPECTION.getValue().equals(inWarehouseType)) {
                // 存在不合格的
                if (unqualifiedNum.compareTo(BigDecimal.ZERO) > 0) {
                    // 存在不合格的 和 合格的  则该产品检验结果为部分合格
                    if (qualifiedNum.compareTo(BigDecimal.ZERO) > 0) {
                        productVo.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
                    } else {
                        // 存在不合格的 但不存在合格的  则该产品检验结果为不合格
                        productVo.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                    }
                } else {
                    // 不存在不合格的  意味着所有的都是合格的
                    productVo.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                }
            } else if (WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(inWarehouseType)) {
                // 抽检时 全部合格才算合格 一个不合格即全部不合格
                if (unqualifiedNum.compareTo(BigDecimal.ZERO) > 0 || qualifiedNum.compareTo(BigDecimal.ZERO) == 0) {
                    productVo.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                } else {
                    productVo.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                }
            } else if (WmsInspectionTypeEnum.FREE_INSPECTION.getValue().equals(inWarehouseType)) {
                // 免检
                productVo.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            }
            updateList.add(productVo);
        }
        return updateList;
    }

    /**
     * 校验产品检验信息是否有效
     *
     * @param reqVoProducts          产品信息
     * @param inspectionProductVoMap 入库检验单关联的产品信息
     * @param orderRelProductsMap    入库检验单关联的产品信息
     * @param isSubmit
     */
    private void validProduct(List<WmsInQualityInspectionProductVo> reqVoProducts,
                              Map<String, WmsInQualityInspectionProductVo> inspectionProductVoMap,
                              Map<String, WmsIbdPdVo> orderRelProductsMap, boolean isSubmit) {

        Integer allInspectionValue = WmsInspectionTypeEnum.ALL_INSPECTION.getValue();
        Integer freeInspectionValue = WmsInspectionTypeEnum.FREE_INSPECTION.getValue();


        Long orgId = SecurityUtil.getUser().getOrgId();
        // 校验是否开启入库检验单
        String paramKey = SysParamKeyEnum.ALLOW_EXCESS_PUT_STORAGE.getParamKey();
        SysParamSetting paramValue = paramSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        boolean allowExcessPutStorage = Objects.nonNull(paramValue)
                && Boolean.TRUE.toString().equalsIgnoreCase(paramValue.getParamValue());

        reqVoProducts.forEach(reqProduct -> {
            String productName = reqProduct.getPdCnName();
            BigDecimal unqualifiedNum = reqProduct.getUnqualifiedNum();
            BigDecimal qualifiedNum = reqProduct.getQualifiedNum();
            if (!isSubmit && Objects.isNull(reqProduct.getUnqualifiedNum()) && Objects.isNull(reqProduct.getQualifiedNum())) {
                return;
            }
            if (unqualifiedNum == null || qualifiedNum == null || reqProduct.getInspectionNum() == null
                    || unqualifiedNum.signum() < 0 || qualifiedNum.signum() < 0) {
                throw new ServiceException(WmsErrorCode.E44404, productName);
            }
            BigDecimal totalNum = qualifiedNum.add(unqualifiedNum);
            Integer inWarehouseType = reqProduct.getInWarehouseType();
            // 源单据中产品信息：按来源产品行定位，同SKU多批次冲突时无法唯一定位
            matchSourceProductForUpdate(reqProduct, orderRelProductsMap);
            // 已生成的检验产品行：同样按来源产品行定位
            WmsInQualityInspectionProductVo productVo = matchInspectionProduct(inspectionProductVoMap, reqProduct);
            BigDecimal inspectionNum = reqProduct.getInspectionNum();
            // 仅抽检方式可更换成全检
            if (allInspectionValue.equals(inWarehouseType)
                    && (freeInspectionValue.equals(productVo.getInWarehouseType()))) {
                throw new ServiceException(WmsErrorCode.E44402, productName);
            }

            // 若不允许超量入库，则全检的检验数量不允许大于订单数量
            // 全检时 合格+不合格 不能小于订单数
            if (!allowExcessPutStorage && allInspectionValue.equals(inWarehouseType)
                    && totalNum.compareTo(inspectionNum) < 0) {
                throw new ServiceException(WmsErrorCode.E44403, productName);
            }
            // 不允许超量入库  并且 当检验方式为全检时 合格数量加不合格数量 是否等于 总数量
            if (!allowExcessPutStorage && allInspectionValue.equals(inWarehouseType)
                    && totalNum.compareTo(inspectionNum) != 0) {
                throw new ServiceException(WmsErrorCode.E44404, productName);
            }
            /*// 存在不合格产品时 产品不合格理由不能为空
            if (unqualifiedNum.compareTo(BigDecimal.ZERO) > 0
                    && CharSequenceUtil.isBlank(reqProduct.getUnqualifiedReason())) {
                throw new ServiceException(WmsErrorCode.E44405, productName);
            }*/
        });
    }


    /**
     * 入库检验单提交审核 保存&提交
     *
     * @param inspectionId    入库检验单id
     * @param inspectionReqVo 入库检验单对象
     * @return 编辑结果
     */

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#inspectionId", statusColumn = "inspection_status")
    public BaseResult<Boolean> submit(Long inspectionId, WmsInQualityInspectionReqVo inspectionReqVo) {
        // 先保存入库检验单信息 更新单据状态为执行中
        this.updateInQualityInspection(inspectionId, true, inspectionReqVo);
        // 查询入库检验单信息
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        // 提交审核流程
        processOperation.createProcess(getPcsSubmitParam(qualityInspection, inspectionId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::afterApproved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(WmsInQualityInspection::getApprovalStatus)
                .start();
        return BaseResult.ofSuccess(true);
    }


    /**
     * 入库检验单审核驳回之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#billId", statusColumn = "inspection_status")
    public PcsBizEventResult rejectAfter(Long billId) {
        log.info("入库检验单审审核驳回 rejectAfter {}", billId);
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(billId);
        if (Objects.isNull(qualityInspection)) {
            log.error("入库检验单审审核驳回 rejectAfter billId = {}", billId);
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        qualityInspection.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        qualityInspection.setApprovalStatus(PcsFlowStateEnum.REJECTED.getCode());
        baseMapper.updateById(qualityInspection);
        return PcsBizEventResult.success();
    }

    /**
     * 校验入库检验单是否可以审核
     *
     * @return #{@link PcsBizEventResult}
     */
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#formId", statusColumn = "inspection_status")
    public PcsBizEventResult afterApproved(Long formId) {
        log.info("入库检验单审核通过  {}", formId);
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(formId);
        if (Objects.isNull(qualityInspection)) {
            log.error("入库检验单审核通过 afterApproved inspectionId={}", formId);
            return PcsBizEventResult.fail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }

        // 更新入库检验单  审核通过后修改审核状态 为已完成
        qualityInspection.setInspectionStatus(BizOrderStatusEnum.COMPLETED.getValue());
        qualityInspection.setApprovalStatus(PcsFlowStateEnum.AGREED.getCode());
        baseMapper.updateById(qualityInspection);
        List<WmsInQualityInspectionProductVo> inspectionProductVos = getInspectionProductVos(qualityInspection, false, false);
        Long preparedBy = null;
        if (NumberUtil.equals(qualityInspection.getInspectionType(), NumberConstants.INTEGER_ZERO)) {
            List<WmsInspectionEntryVo> entryVos = CollUtil.trans(inspectionProductVos, i -> {
                WmsInspectionEntryVo entryVo = new WmsInspectionEntryVo();
                BeanUtil.copyProperties(i, entryVo);
                entryVo.setPdId(i.getPdId());
                if (Objects.equals(i.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue())) {
                    entryVo.setQualifiedNum(BigDecimal.ZERO);
                } else if (Objects.equals(i.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
                    entryVo.setQualifiedNum(i.getInspectionArriveNum());
                }
                return entryVo;
            }).stream().collect(Collectors.toList());
            // 回填入库单/生产入库单数据
            if (Objects.equals(qualityInspection.getSourceBillType(),
                    BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
                PmProductionEntry productionEntry = productionEntryMapper.selectById(qualityInspection.getSourceBillId());
                if (Objects.isNull(productionEntry)) {
                    throw new ServiceException(WmsErrorCode.PRODUCTION_ENTRY_NOT_EXIST);
                }
                preparedBy = productionEntry.getPreparedBy();
                pmAutoProductionEntryService.inspectionEntry(qualityInspection.getSourceBillId(), entryVos);
            } else if (Objects.equals(qualityInspection.getSourceBillType(),
                    BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
                WmsEntryBase entryBase = entryBaseMapper.selectById(qualityInspection.getSourceBillId());
                if (Objects.isNull(entryBase)) {
                    throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
                }
                preparedBy = entryBase.getPreparedBy();
                wmsAutoEntryService.inspectionEntry(qualityInspection.getSourceBillId(), entryVos);
            } else if (Objects.equals(qualityInspection.getSourceBillType(),
                    BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
                PmOutsourcingEntry entryBase = outsourcingEntryMapper.selectById(qualityInspection.getSourceBillId());
                if (Objects.isNull(entryBase)) {
                    throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
                }
                preparedBy = entryBase.getPreparedBy();
                pmAutoOutsourcingEntryService.inspectionEntry(qualityInspection.getSourceBillId(), entryVos);
            } else if (Objects.equals(qualityInspection.getSourceBillType(),
                    BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue())) {
                WmsSaleReturnEntry entryBase = saleReturnEntryMapper.selectById(qualityInspection.getSourceBillId());
                if (Objects.isNull(entryBase)) {
                    throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
                }
                preparedBy = entryBase.getPreparedBy();
                wmsAutoReturnEntryService.inspectionReturnEntry(qualityInspection.getSourceBillId(), entryVos);
            }
        }
        if (Objects.nonNull(preparedBy)) {
            pushMessage(qualityInspection, preparedBy);
        }
        return PcsBizEventResult.success();
    }

    private void pushMessage(WmsInQualityInspection inspection, Long preparedBy) {
        log.info("claim pushMessage, id:{}", inspection.getInspectionId());
        Object[] contentParams = {BizSourceBillTypeEnum.getDescByValue(inspection.getSourceBillType()), inspection.getSourceBillCode(), inspection.getInspectionCode()};
        MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(preparedBy));
        pushParam.setBodyParam(bodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(inspection.getSourceBillId(),
                BizSourceBillTypeEnum.getByValue(inspection.getSourceBillType()), inspection.getSourceBillCode(), inspection.getCreateBy()));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(inspection.getInspectionId(),
                BizSourceBillTypeEnum.IN_QUALITY_INSPECTION, inspection.getInspectionCode(), inspection.getInspectorId()));
        MessagePushUtil.syncPushMessage(MessageKeyEnum.IN_QUALITY_INSPECTION_FINISH, pushParam);
    }


    /**
     * 制单人列表
     *
     * @return #{@link WmsInQualityInspection}
     */
    public BaseResult<List<WmsInQualityInspection>> getInspectorList(WmsInQualityInspectionSearchVo searchVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<WmsInQualityInspection> data = baseMapper.getInspectorList(orgId, searchVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (Objects.equals(i.getInspectorId(), CommonConstants.SYSTEM_BY)) {
                i.setInspectorName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }


    /**
     * 源制单人列表
     *
     * @return #{@link WmsInQualityInspection}
     */
    public BaseResult<List<WmsInQualityInspection>> getSourceInspectorList(WmsInQualityInspectionSearchVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Locale locale = UserLocaleContextHolder.getLocale();
        Long orgId = user.getOrgId();
        List<WmsInQualityInspection> sourceInspectorList = baseMapper.getSourceInspectorList(orgId, searchVo);
        sourceInspectorList.forEach(i -> {
            if (Objects.equals(i.getSourceBillUserId(), CommonConstants.SYSTEM_BY)) {
                i.setSourceBillUserName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(sourceInspectorList);
    }


    /**
     * 入库检验单取消提交
     *
     * @param inspectionId 入库检验单id
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> cancel(Long inspectionId) {
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection)) {
            log.error("inQualityInspection cancel inspectionId={}", inspectionId);
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }

        //  取消流程
        BaseResult<Object> baseResult = processOperation.cancel(inspectionId);
        if (baseResult.isSuccess()) {
            // 更新单据检验状态为 未完成
            LambdaUpdateWrapper<WmsInQualityInspection> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.set(WmsInQualityInspection::getInspectionStatus, BizOrderStatusEnum.UN_COMPLETED.getValue());
            updateWrapper.set(WmsInQualityInspection::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode());
            updateWrapper.eq(WmsInQualityInspection::getInspectionId, inspectionId);
            update(updateWrapper);
        }
        return baseResult;
    }

    public BaseResult<Page<WmsAppInQualityInspectionPageRespVo>> getAppPage(WmsInQualityInspectionAppSearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        Page<WmsInQualityInspection> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getInspectionAppList(page, searchVo));
    }

    public BaseResult<WmsAppInQualityInspectionDetailRespVo> getAppDetail(Long id) {
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(qualityInspection) || !Objects.equals(qualityInspection.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        List<WmsInQualityInspectionProductVo> products = getInspectionProductVos(qualityInspection, true, true);
        WmsAppInQualityInspectionDetailVo baseVo = new WmsAppInQualityInspectionDetailVo();
        BeanUtils.copyProperties(qualityInspection, baseVo);
        WmsAppInQualityInspectionDetailRespVo vo = new WmsAppInQualityInspectionDetailRespVo();
        vo.setProducts(products);
        // 查询入库检验单关联的附件信息
        List<BizFileResp> sysFiles = fileRelatedSearchService.getFullFileByObjId(id);
        vo.setBaseVo(baseVo);
        vo.setProducts(products);
        vo.setFiles(sysFiles);
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 保存或提交 App 入库检验结果，批次关闭时按产品和 SKU 汇总输入并回写真实检验行。
     *
     * @param inspectionId 检验单ID
     * @param isSubmit 是否提交审核
     * @param inspectionVo App 检验单信息
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> updateApp(Long inspectionId, boolean isSubmit, WmsAppInQualityInspectionDetailReqVo inspectionVo) {
        log.info("保存 App 入库检验结果，inspectionId={}，isSubmit={}", inspectionId, isSubmit);
        WmsAppInQualityInspectionDetailVo baseVo = inspectionVo.getBaseVo();
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection)) {
            log.error("in_quality_inspection_not_exist inspectionId={}", inspectionId);
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        BizOrderLockService.verifyLock(inspectionId, qualityInspection.getCreateBy(),
                BizSourceBillTypeEnum.IN_QUALITY_INSPECTION);

        // 1. 校验检验单当前流程状态。
        BaseResult<Object> checkProcessResult = processOperation.checkProcessStatusIsCanBeEdit(inspectionId);
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }
        // 2. 按当前批次模式展开 SKU 汇总输入并回写真实检验行。
        List<WmsInQualityInspectionProductVo> products =
                inspectionProductService.getProductByInspectionId(qualityInspection.getInspectionId());

        List<WmsInQualityInspectionProduct> inspectionProducts = this.dealAppProducts(inspectionVo.getProducts(),
                qualityInspection, products, isSubmit);
        inspectionProductService.updateBatchById(inspectionProducts);
        // 3. 更新检验单、流程状态及附件。
        SecurityUserInfo user = SecurityUtil.getUser();
        // 入库检验可修改字段  orderRemarks printTemplateId
        qualityInspection.setOrderRemarks(baseVo.getOrderRemarks());
        qualityInspection.setInspectorId(user.getUserId());
        qualityInspection.setInspectorName(user.getRealName());
        // 表单提交时关联流程id
        qualityInspection.setInstanceId(baseVo.getInstanceId());
        setInspectionResult(qualityInspection, inspectionProductService.getProduct(inspectionId));
        updateBillStatus(inspectionId, isSubmit, qualityInspection);
        baseMapper.updateById(qualityInspection);
        // 入库检验单附件处理
        sysFileService.updateFileRelated(inspectionVo.getFileReq(), inspectionId);
        log.info("App 入库检验结果保存完成，inspectionId={}，updatedRows={}", inspectionId, inspectionProducts.size());
        return BaseResult.ofSuccess();
    }

    /**
     * 保存|提交 处理入库检验单产品信息
     *
     * @param productVos        入库检验单入参信息
     * @param qualityInspection 入库检验单
     * @param isSubmit
     * @return #{@link WmsInQualityInspectionProduct}
     */
    @NotNull
    private List<WmsInQualityInspectionProduct> dealAppProducts(List<WmsInQualityInspectionProductVo> productVos,
                                                                WmsInQualityInspection qualityInspection,
                                                                List<WmsInQualityInspectionProductVo> products,
                                                                boolean isSubmit) {

        Integer sourceBillType = qualityInspection.getSourceBillType();
        Long sourceBillId = qualityInspection.getSourceBillId();

        // 检验产品行按来源产品行定位：同SKU多批次退货入库会生成多条相同pdId的检验行，不能用pdId做键
        Map<String, WmsInQualityInspectionProductVo> inspectionProductVoMap = buildInspectionProductMap(products);
        // 查询源单据关联的产品信息
        List<WmsIbdPdVo> orderRelProducts =
                inspectionProductService.getOrderRelProducts(sourceBillType, sourceBillId);
        Map<String, WmsIbdPdVo> orderRelProductsMap = buildSourceProductMap(orderRelProducts);

        List<WmsInQualityInspectionProductVo> requests = expandInspectionRequests(
                productVos, inspectionProductVoMap, isSubmit);
        // 校验产品检验是否有效
        validProduct(requests, inspectionProductVoMap, orderRelProductsMap, isSubmit);
        // 组装入库检验单产品信息
        return buildSaveProducts(inspectionProductVoMap, requests, isSubmit);
    }

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#inspectionId", statusColumn = "inspection_status")
    public BaseResult<Boolean> submitApp(Long inspectionId, WmsAppInQualityInspectionDetailReqVo inspectionVo) {
        // 先保存入库检验单信息 更新单据状态为执行中
        this.updateApp(inspectionId, true, inspectionVo);
        // 查询入库检验单信息
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        // 提交审核流程
        processOperation.createProcess(getPcsSubmitParam(qualityInspection, inspectionId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::afterApproved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(WmsInQualityInspection::getApprovalStatus)
                .start();
        return BaseResult.ofSuccess(true);
    }

    /**
     * 保存 App 单个检验产品的结果，批次关闭时按 SKU 汇总组定位真实检验行。
     *
     * @param p 检验产品结果
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInQualityInspection.class, ids = "#p.inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> updateProduct(WmsInQualityInspectionProductVo p) {
        log.info("更新单个入库检验产品结果，inspectionId={}，productId={}",
                p == null ? null : p.getInspectionId(), p == null ? null : p.getId());
        // 1. 校验产品检验数量。
        if (p == null || p.getInspectionNum() == null || p.getInspectionArriveNum() == null
                || p.getQualifiedNum() == null || p.getUnqualifiedNum() == null
                || p.getQualifiedNum().signum() < 0 || p.getUnqualifiedNum().signum() < 0) {
            throw new ServiceException(WmsErrorCode.E44404, p == null ? StringUtils.EMPTY : p.getPdCode());
        }
        if (Objects.equals(p.getInWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())
                && p.getInspectionArriveNum().compareTo(p.getInspectionNum()) > 0) {
            throw new ServiceException(WmsErrorCode.E44398, p.getPdCode());
        }
        if (p.getInspectionArriveNum().compareTo(p.getInspectionNum()) < 0) {
            throw new ServiceException(WmsErrorCode.E44399, p.getPdCode());
        }
        if (p.getQualifiedNum().add(p.getUnqualifiedNum()).compareTo(p.getInspectionNum()) != 0
                && CharSequenceUtil.isBlank(p.getUnqualifiedReason())) {
            throw new ServiceException(WmsErrorCode.E44400, p.getPdCode());
        }
        // 2. 定位检验单并校验流程状态。
        Long inspectionId = p.getInspectionId();
        WmsInQualityInspection qualityInspection = this.baseMapper.queryById(inspectionId);
        if (Objects.isNull(qualityInspection)) {
            log.error("in_quality_inspection_not_exist inspectionId={}", inspectionId);
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        BizOrderLockService.verifyLock(inspectionId, qualityInspection.getCreateBy(),
                BizSourceBillTypeEnum.IN_QUALITY_INSPECTION);

        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation.checkProcessStatusIsCanBeEdit(inspectionId);
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }
        // 3. 按当前批次模式定位并更新真实检验行。
        List<WmsInQualityInspectionProductVo> products =
                inspectionProductService.getProductByInspectionId(qualityInspection.getInspectionId());
        List<WmsInQualityInspectionProduct> inspectionProducts = this.dealAppProducts(Collections.singletonList(p),
                qualityInspection, products, Boolean.FALSE);
        inspectionProductService.updateBatchById(inspectionProducts);
        // 更新入库检验结果
        SecurityUserInfo user = SecurityUtil.getUser();
        qualityInspection.setInspectorId(user.getUserId());
        qualityInspection.setInspectorName(user.getRealName());
        setInspectionResult(qualityInspection, inspectionProductService.getProduct(inspectionId));
        updateBillStatus(inspectionId, Boolean.FALSE, qualityInspection);
        boolean updated = baseMapper.updateById(qualityInspection) > 0;
        log.info("单个入库检验产品结果更新完成，inspectionId={}，updated={}", inspectionId, updated);
        return BaseResult.ofSuccess(updated);
    }

    /**
     * 获取 App 检验产品详情，批次关闭时返回对应产品和 SKU 的汇总行。
     *
     * @param id 检验产品行ID
     * @return 检验产品详情
     */
    public BaseResult<WmsInQualityInspectionProductVo> getAppDetailProduct(Long id) {
        WmsInQualityInspectionProduct wmsInQualityInspectionProduct = inspectionProductService.getById(id);
        if (wmsInQualityInspectionProduct == null) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_IN_THE_INBOUND_INSPECTION_ORDER_DOES_NOT_EXIST);
        }
        WmsInQualityInspection inQualityInspection = baseMapper.selectById(wmsInQualityInspectionProduct.getInspectionId());
        if (inQualityInspection == null) {
            return BaseResult.ofFail(WmsErrorCode.IN_QUALITY_INSPECTION_NOT_EXIST);
        }
        if (!batchSwitchService.enabled()) {
            List<WmsInQualityInspectionProductVo> inspectionRows =
                    inspectionProductService.getProductByInspectionId(inQualityInspection.getInspectionId());
            WmsInQualityInspectionProductVo matchedRow = inspectionRows.stream()
                    .filter(row -> Objects.equals(row.getId(), id)).findFirst().orElse(null);
            if (matchedRow == null) {
                return BaseResult.ofFail(WmsErrorCode.PRODUCT_IN_THE_INBOUND_INSPECTION_ORDER_DOES_NOT_EXIST);
            }
            String skuGroupKey = inspectionSkuGroupKey(matchedRow);
            return formatInspectionProductVos(inQualityInspection, true, true, inspectionRows).stream()
                    .filter(item -> Objects.equals(inspectionSkuGroupKey(item), skuGroupKey))
                    .findFirst().map(BaseResult::ofSuccess)
                    .orElseGet(() -> BaseResult.ofFail(
                            WmsErrorCode.PRODUCT_IN_THE_INBOUND_INSPECTION_ORDER_DOES_NOT_EXIST));
        }
        List<WmsIbdPdVo> orderRelProducts = inspectionProductService.getOrderRelProducts(inQualityInspection.getSourceBillType(),
                inQualityInspection.getSourceBillId());
        // 同SKU多批次来源不能按pdId做键，改为按来源产品行定位
        Map<String, WmsIbdPdVo> productRespVoMap = buildSourceProductMap(orderRelProducts);
        Map<Long, String> pdMainImgPathMap = pdImgAlbumRelationService.selectPdMainImgPathMap(
                Collections.singletonList(wmsInQualityInspectionProduct.getPdId()));

        WmsInQualityInspectionProductVo product = new WmsInQualityInspectionProductVo();
        BeanUtils.copyProperties(wmsInQualityInspectionProduct, product);
        WmsIbdPdVo source = matchSourceProduct(product, productRespVoMap);
        if (Objects.nonNull(source)) {
            product.setPdNum(source.getOrderNum());
            product.setPdCnName(source.getPdCnName());
            product.setPdCode(source.getPdCode());
            product.setSkuPdCode(source.getSkuPdCode());
            product.setSkuPdId(source.getSkuPdId());
            product.setMeterUnitName(source.getMeterUnitName());
            product.setPdMainPath(pdMainImgPathMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
            product.setUnitPrice(source.getUnitPrice());
            product.setPdCnModel(source.getPdCnModel());
            product.setSpecsCnName(source.getSpecsCnName());
        }
        return BaseResult.ofSuccess(product);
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
        List<WmsInQualityInspection> manages = this.list(new LambdaQueryWrapper<WmsInQualityInspection>()
                .in(WmsInQualityInspection::getInspectionId, ids));
        for (WmsInQualityInspection info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getInspectionCode());
            model.setObjId(info.getInspectionId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取pcs提交参数
     *
     * @param qualityInspection 入库检验单
     * @param inspectionId      入库检验单ID
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsInQualityInspection qualityInspection, Long inspectionId) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(qualityInspection.getInstanceId());
        p.setFormId(inspectionId);
        p.setFormCode(qualityInspection.getInspectionCode());
        p.setBillDate(qualityInspection.getCreateTime());
        p.setPreparedBy(qualityInspection.getInspectorId());
        p.setPreparedName(qualityInspection.getInspectorName());
        p.setBillType(BizSourceBillTypeEnum.IN_QUALITY_INSPECTION.getValue());
        p.setBizFormData(qualityInspection);
        return p;
    }
}
