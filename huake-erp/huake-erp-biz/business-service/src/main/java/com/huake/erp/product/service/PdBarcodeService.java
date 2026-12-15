package com.huake.erp.product.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.zxing.BarcodeFormat;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.enums.PdBarcodeSourceTypeEnum;
import com.huake.erp.product.enums.PdBarcodeStatusEnum;
import com.huake.erp.product.enums.PdBarcodeSymbologyEnum;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.vo.req.PdBarcodeBindReqVo;
import com.huake.erp.product.vo.req.PdBarcodeEnableStatusReqVo;
import com.huake.erp.product.vo.req.PdBarcodePackageOptionReqVo;
import com.huake.erp.product.vo.req.PdBarcodePageReqVo;
import com.huake.erp.product.vo.req.PdBarcodePrintListReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSaveReqVo;
import com.huake.erp.product.vo.req.PdBarcodeScanReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSetPrimaryReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSummaryReqVo;
import com.huake.erp.product.vo.resp.PdBarcodeBindRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePackageOptionRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePageRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePrintListRespVo;
import com.huake.erp.product.vo.resp.PdBarcodeSummaryRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.util.BarcodeLabelPdfUtil;
import com.huake.erp.system.util.BarcodeLabelRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 产品 SKU 条码主数据服务。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Slf4j
@Service
public class PdBarcodeService extends ServiceImpl<PdSkuBarcodeMapper, PdSkuBarcode> {

    /** 产品条码标签 PDF 下载文件名（不含中文，避免响应头编码问题） */
    private static final String PDF_FILE_NAME = "product_barcode_print.pdf";

    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdPackageService pdPackageService;

    /**
     * 分页查询 SKU 条码。
     */
    public BaseResult<Page<PdBarcodePageRespVo>> page(PdBarcodePageReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdInfoSku sku = requireSku(req.getSkuPdId(), user.getOrgId());
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), sku.getIsEnabled())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_DISABLED);
        }
        req.setKeyword(StrUtil.blankToDefault(req.getKeyword(), null));
        if (req.getKeyword() != null) {
            req.setKeyword(req.getKeyword().strip());
        }
        Page<PdBarcodePageRespVo> page = new Page<>(safePageNum(req.getPageNum()), safePageSize(req.getPageSize()));
        Page<PdBarcodePageRespVo> result = baseMapper.selectPageVo(page, req, user.getOrgId());
        result.getRecords().forEach(item -> {
            item.setSymbologyName(symbologyName(item.getSymbology()));
            item.setSourceTypeName(sourceName(item.getSourceType()));
            item.setPrimaryFlag(Boolean.TRUE.equals(item.getPrimaryFlag()));
        });
        return BaseResult.ofSuccess(result);
    }

    /**
     * 统计单个 SKU 的条码数量（供货商行点击条码数字进入条码信息时查询）。
     */
    public BaseResult<PdBarcodeSummaryRespVo> summary(PdBarcodeSummaryReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        requireSku(req.getSkuPdId(), user.getOrgId());
        PdBarcodeSummaryRespVo result = baseMapper.selectSummary(req.getSkuPdId(), user.getOrgId());
        if (result == null) {
            result = new PdBarcodeSummaryRespVo();
        }
        result.setSkuPdId(req.getSkuPdId());
        result.setMaintainedCount(defaultLong(result.getMaintainedCount()));
        result.setEnabledCount(defaultLong(result.getEnabledCount()));
        result.setPackageCount(defaultLong(result.getPackageCount()));
        result.setDisabledCount(defaultLong(result.getDisabledCount()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询当前 SKU 可绑定的包装规格候选列表。
     * 仅返回 SKU 级（relatedType=1）、未逻辑删除且换算率大于 0 的包装规格，
     * 供条码新增与内部生成弹窗的包装规格下拉使用，返回字段按页面需要收敛。
     */
    public BaseResult<List<PdBarcodePackageOptionRespVo>> packageOptions(PdBarcodePackageOptionReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdInfoSku sku = requireSku(req.getSkuPdId(), user.getOrgId());
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), sku.getIsEnabled())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_DISABLED);
        }
        List<PdPackage> packs = pdPackageService.list(new LambdaQueryWrapper<PdPackage>()
                .eq(PdPackage::getPdId, sku.getSkuPdId())
                .eq(PdPackage::getRelatedType, PdSpuSkuEnum.SKU.getType())
                .orderByAsc(PdPackage::getSort));
        List<PdBarcodePackageOptionRespVo> result = new ArrayList<>(packs.size());
        for (PdPackage pack : packs) {
            if (pack.getPackageCount() == null || pack.getPackageCount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            PdBarcodePackageOptionRespVo vo = new PdBarcodePackageOptionRespVo();
            vo.setPackageId(pack.getPackageId());
            vo.setPackageModes(pack.getPackageModes());
            vo.setPackageUnit(pack.getPackageUnit());
            vo.setPackageCount(pack.getPackageCount());
            vo.setMeterUnitName(pack.getMeterUnitName());
            result.add(vo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增厂家条码或更新启用条码备注。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> save(PdBarcodeSaveReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (req.getBarcodeId() != null) {
            // 更新模式：备注/主码/状态可修改，忽略条码编号、码制、SKU、包装规格
            return update(req, user);
        }
        if (req.getBarcode() == null || req.getSymbology() == null || req.getSkuPdId() == null || req.getPackageId() == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_FORMAT_INVALID);
        }
        validateBarcode(req.getBarcode(), req.getSymbology());
        PdInfoSku sku = requireSku(req.getSkuPdId(), user.getOrgId());
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), sku.getIsEnabled())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_DISABLED);
        }
        PdPackage pack = requirePackage(req.getPackageId(), sku);
        String barcode = req.getBarcode().strip();
        if (baseMapper.selectByBarcode(barcode, user.getOrgId()) != null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_DUPLICATE);
        }
        PdSkuBarcode skuBarcode = newManufacturerBarcode(sku, pack.getPackageId(), barcode, req.getSymbology(),
                Boolean.TRUE.equals(req.getPrimaryFlag()), user.getTenantId());
        skuBarcode.setRemark(normalizeRemark(req.getRemark()));
        if (Objects.equals(YesNoEnum.YES.getValue(), skuBarcode.getIsPrimary())) {
            baseMapper.clearPrimary(skuBarcode.getSkuPdId(), user.getOrgId());
        }
        save(skuBarcode);
        return BaseResult.ofSuccess();
    }

    /**
     * 组装一条启用的厂家条码（未入库）。页面新增与产品导入共用，主码防重键在这里统一生成。
     * 设为主码时，调用方须先清掉该 SKU 原有的主码（{@code clearPrimary}）。
     *
     * @param sku       条码所属 SKU（取组织、产品）
     * @param packageId SKU 层包装
     * @param barcode   条码（已校验、已去首尾空格）
     * @param symbology 码制
     * @param primary   是否设为主码
     * @param tenantId  租户
     * @return 条码记录
     */
    public PdSkuBarcode newManufacturerBarcode(PdInfoSku sku, Long packageId, String barcode, Integer symbology,
                                               boolean primary, Long tenantId) {
        PdSkuBarcode skuBarcode = new PdSkuBarcode();
        skuBarcode.setBarcodeId(IdWorker.getId());
        skuBarcode.setOrgId(sku.getOrgId());
        skuBarcode.setTenantId(tenantId);
        skuBarcode.setPdId(sku.getPdId());
        skuBarcode.setSkuPdId(sku.getSkuPdId());
        skuBarcode.setPackageId(packageId);
        skuBarcode.setBarcode(barcode);
        skuBarcode.setSymbology(symbology);
        skuBarcode.setSourceType(PdBarcodeSourceTypeEnum.MANUFACTURER.getValue());
        skuBarcode.setStatus(PdBarcodeStatusEnum.ENABLED.getValue());
        skuBarcode.setIsPrimary(primary ? YesNoEnum.YES.getValue() : YesNoEnum.NO.getValue());
        skuBarcode.setPrimaryGuardKey(primary ? primaryGuardKey(sku.getSkuPdId(), sku.getOrgId()) : null);
        return skuBarcode;
    }

    /**
     * 更新厂家条码：备注、主码、状态（启用/停用）可修改；条码编号、码制、SKU、包装规格为绑定字段，忽略不更新。
     * 停用（status=1）时 {@code reasonRemark} 必填，同一事务清除主码并登记 WMS 停用派发；停用条码允许重新启用（status=0）。
     */
    private BaseResult<Void> update(PdBarcodeSaveReqVo req, SimpleUserInfo user) {
        PdSkuBarcode old = getOwn(req.getBarcodeId(), user.getOrgId());
        if (old == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_NOT_FOUND);
        }
        Integer status = req.getStatus();
        boolean statusInvalid = status != null && !Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), status)
                && !Objects.equals(PdBarcodeStatusEnum.DISABLED.getValue(), status);
        if (statusInvalid) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.equals(PdBarcodeStatusEnum.DISABLED.getValue(), status)) {
            return disableInternal(req, old, user);
        }
        // 重新启用：从停用恢复，清除停用信息；已启用则状态无变化
        if (Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), status) && Objects.equals(PdBarcodeStatusEnum.DISABLED.getValue(), old.getStatus())) {
            BaseResult<Void> enabledResult = applyEnable(old, user);
            if (!enabledResult.isSuccess()) {
                return enabledResult;
            }
        }
        // 主码变更
        if (req.getPrimaryFlag() != null) {
            if (req.getPrimaryFlag()) {
                if (!Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), old.getStatus())) {
                    return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_TARGET_DISABLED);
                }
                if (!Objects.equals(YesNoEnum.YES.getValue(), old.getIsPrimary())) {
                    baseMapper.clearPrimary(old.getSkuPdId(), user.getOrgId());
                    String guardKey = primaryGuardKey(old.getSkuPdId(), user.getOrgId());
                    boolean set = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                            .eq(PdSkuBarcode::getBarcodeId, old.getBarcodeId())
                            .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                            .set(PdSkuBarcode::getIsPrimary, YesNoEnum.YES.getValue())
                            .set(PdSkuBarcode::getPrimaryGuardKey, guardKey));
                    if (!set) {
                        return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
                    }
                    old.setIsPrimary(YesNoEnum.YES.getValue());
                    old.setPrimaryGuardKey(guardKey);
                }
            } else if (Objects.equals(YesNoEnum.YES.getValue(), old.getIsPrimary())) {
                boolean cleared = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                        .eq(PdSkuBarcode::getBarcodeId, old.getBarcodeId())
                        .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                        .eq(PdSkuBarcode::getIsPrimary, YesNoEnum.YES.getValue())
                        .set(PdSkuBarcode::getIsPrimary, YesNoEnum.NO.getValue())
                        .set(PdSkuBarcode::getPrimaryGuardKey, null));
                if (!cleared) {
                    return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
                }
                old.setIsPrimary(YesNoEnum.NO.getValue());
                old.setPrimaryGuardKey(null);
            }
        }
        // 备注
        String remark = normalizeRemark(req.getRemark());
        if (!Objects.equals(remark, old.getRemark())) {
            boolean updated = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                    .eq(PdSkuBarcode::getBarcodeId, old.getBarcodeId())
                    .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                    .set(PdSkuBarcode::getRemark, remark));
            if (!updated) {
                return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
            }
            old.setRemark(remark);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 停用厂家条码：原因必填，同一事务清除主码并登记 WMS 停用派发；停用条码可重新启用。
     * 已停用条码重复停用幂等成功，直接结束停用逻辑，不重复登记停用。
     */
    private BaseResult<Void> disableInternal(PdBarcodeSaveReqVo req, PdSkuBarcode old, SimpleUserInfo user) {
        if (!Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), old.getStatus())) {
            return BaseResult.ofSuccess();
        }
        String reason = req.getReasonRemark() == null ? null : req.getReasonRemark().strip();
        if (reason == null || reason.isEmpty() || reason.length() > 200) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return applyDisable(old, reason, user);
    }

    /**
     * 原子停用条码：条件更新置为停用并清除主码、记录停用审计；原因可为空（启用状态切换接口不强制）。
     * 条件更新失败时重查最新记录，已被并发停用则幂等成功，否则返回稳定冲突。
     *
     * @param old    目标条码当前记录，成功后同步内存状态
     * @param reason 停用原因，可为 null
     * @param user   当前操作用户
     * @return 停用结果
     */
    private BaseResult<Void> applyDisable(PdSkuBarcode old, String reason, SimpleUserInfo user) {
        boolean updated = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                .eq(PdSkuBarcode::getBarcodeId, old.getBarcodeId())
                .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                .eq(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.ENABLED.getValue())
                .set(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.DISABLED.getValue())
                .set(PdSkuBarcode::getIsPrimary, YesNoEnum.NO.getValue())
                .set(PdSkuBarcode::getPrimaryGuardKey, null)
                .set(PdSkuBarcode::getDisabledReason, reason)
                .set(PdSkuBarcode::getDisabledBy, user.getUserId())
                .set(PdSkuBarcode::getDisabledAt, new Date())
                .set(PdSkuBarcode::getUpdateBy, user.getUserId()));
        if (!updated) {
            // 并发下状态已变化：重查最新记录，已被停用则幂等成功，否则返回稳定冲突
            PdSkuBarcode current = getOwn(old.getBarcodeId(), user.getOrgId());
            if (current == null || !Objects.equals(PdBarcodeStatusEnum.DISABLED.getValue(), current.getStatus())) {
                return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
            }
        }
        old.setStatus(PdBarcodeStatusEnum.DISABLED.getValue());
        old.setIsPrimary(YesNoEnum.NO.getValue());
        old.setPrimaryGuardKey(null);
        old.setDisabledReason(reason);
        old.setDisabledBy(user.getUserId());
        old.setDisabledAt(new Date());
        return BaseResult.ofSuccess();
    }

    /**
     * 原子启用条码：条件更新从停用恢复并清除停用审计信息。
     * 条件更新失败时重查最新记录，已被并发启用则幂等成功，否则返回稳定冲突。
     *
     * @param old  目标条码当前记录，成功后同步内存状态
     * @param user 当前操作用户
     * @return 启用结果
     */
    private BaseResult<Void> applyEnable(PdSkuBarcode old, SimpleUserInfo user) {
        boolean enabled = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                .eq(PdSkuBarcode::getBarcodeId, old.getBarcodeId())
                .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                .eq(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.DISABLED.getValue())
                .set(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.ENABLED.getValue())
                .set(PdSkuBarcode::getDisabledReason, null)
                .set(PdSkuBarcode::getDisabledBy, null)
                .set(PdSkuBarcode::getDisabledAt, null)
                .set(PdSkuBarcode::getUpdateBy, user.getUserId()));
        if (!enabled) {
            // 并发下状态已变化：重查最新记录，已被启用则幂等成功，否则返回稳定冲突
            PdSkuBarcode current = getOwn(old.getBarcodeId(), user.getOrgId());
            if (current == null || !Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), current.getStatus())) {
                return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
            }
        }
        old.setStatus(PdBarcodeStatusEnum.ENABLED.getValue());
        old.setDisabledReason(null);
        old.setDisabledBy(null);
        old.setDisabledAt(null);
        return BaseResult.ofSuccess();
    }

    /**
     * 手机现场绑定厂家条码，复用厂家条码新增校验。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PdBarcodeBindRespVo> bind(PdBarcodeBindReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdBarcodeSaveReqVo saveReq = new PdBarcodeSaveReqVo();
        saveReq.setBarcode(req.getBarcode());
        saveReq.setSymbology(req.getSymbology());
        saveReq.setSkuPdId(req.getSkuPdId());
        saveReq.setPackageId(req.getPackageId());
        saveReq.setPrimaryFlag(req.getPrimaryFlag());
        saveReq.setRemark(req.getRemark());
        BaseResult<Void> saved = save(saveReq);
        if (!saved.isSuccess()) {
            return BaseResult.ofFail(saved.getCode(), saved.getMsg());
        }
        PdSkuBarcode skuBarcode = baseMapper.selectByBarcode(saveReq.getBarcode(), user.getOrgId());
        if (skuBarcode == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_NOT_FOUND);
        }
        // 包装单位与换算率实时读取包装规格，不依赖条码表快照
        PdPackage pack = pdPackageService.getById(skuBarcode.getPackageId());
        PdBarcodeBindRespVo result = new PdBarcodeBindRespVo();
        result.setBarcodeId(skuBarcode.getBarcodeId());
        result.setBarcode(skuBarcode.getBarcode());
        result.setSymbology(skuBarcode.getSymbology());
        result.setConversionRate(pack == null ? null : pack.getPackageCount());
        result.setMeterUnitName(pack == null ? null : pack.getMeterUnitName());
        result.setPrimaryFlag(Objects.equals(YesNoEnum.YES.getValue(), skuBarcode.getIsPrimary()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 移动端扫产品条码校验（采购入库）：确认条码存在、启用且属于当前操作的 SKU。
     * <p>纯校验接口，通过返回空成功、不回显数据；扫码不限主条码与来源，启用即可。</p>
     *
     * @param req 扫码请求（条码内容 + 当前操作的产品 SKU ID）
     * @return 校验结果
     */
    public BaseResult<Void> scanProduct(PdBarcodeScanReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdSkuBarcode barcode = baseMapper.selectByBarcode(req.getBarcode().strip(), user.getOrgId());
        if (barcode == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_NOT_FOUND);
        }
        if (!Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), barcode.getStatus())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_ALREADY_DISABLED);
        }
        if (!Objects.equals(req.getSkuPdId(), barcode.getSkuPdId())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_MISMATCH);
        }
        PdInfoSku sku = pdInfoSkuService.getById(barcode.getSkuPdId());
        if (sku == null || !Objects.equals(user.getOrgId(), sku.getOrgId()) || sku.getIsEnabled() == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_NOT_FOUND);
        }
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), sku.getIsEnabled())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_SKU_DISABLED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 切换同一 SKU 的唯一主条码。
     * 目标为非主条码时设为主条码，目标已是当前主条码时取消主条码设置。
     * 并发切换由主码守卫唯一索引与条件更新兜底，无需前端幂等键。
     *
     * @param req 主条码切换请求
     * @return 切换结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> setPrimary(PdBarcodeSetPrimaryReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdSkuBarcode target = getOwn(req.getBarcodeId(), user.getOrgId());
        if (target == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_NOT_FOUND);
        }
        if (!Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), target.getStatus())) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_TARGET_DISABLED);
        }

        PdSkuBarcode currentPrimary = baseMapper.selectPrimary(target.getSkuPdId(), user.getOrgId());
        if (Objects.equals(YesNoEnum.YES.getValue(), target.getIsPrimary())) {
            if (currentPrimary == null) {
                return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_NOT_FOUND);
            }
            if (!Objects.equals(currentPrimary.getBarcodeId(), target.getBarcodeId())) {
                return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
            }
            boolean cancelled = update(new LambdaUpdateWrapper<PdSkuBarcode>()
                    .eq(PdSkuBarcode::getBarcodeId, target.getBarcodeId())
                    .eq(PdSkuBarcode::getOrgId, user.getOrgId())
                    .eq(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.ENABLED.getValue())
                    .eq(PdSkuBarcode::getIsPrimary, YesNoEnum.YES.getValue())
                    .set(PdSkuBarcode::getIsPrimary, YesNoEnum.NO.getValue())
                    .set(PdSkuBarcode::getPrimaryGuardKey, null));
            if (!cancelled) {
                PdSkuBarcode latestPrimary = baseMapper.selectPrimary(target.getSkuPdId(), user.getOrgId());
                return BaseResult.ofFail(latestPrimary == null
                        ? ProductErrorCode.PD_BARCODE_PRIMARY_NOT_FOUND
                        : ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
            }
            return BaseResult.ofSuccess();
        }

        boolean changed = currentPrimary == null || !Objects.equals(currentPrimary.getBarcodeId(), target.getBarcodeId());
        if (changed && !makePrimary(target)) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRIMARY_CONFLICT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 把一条启用的条码设为其 SKU 的主码：先清掉该 SKU 原有主码。页面设主码与产品导入共用。
     *
     * @param target 条码（须属于当前组织）
     * @return 是否设置成功（条码已停用或并发冲突时为 false）
     */
    public boolean makePrimary(PdSkuBarcode target) {
        baseMapper.clearPrimary(target.getSkuPdId(), target.getOrgId());
        return update(new LambdaUpdateWrapper<PdSkuBarcode>().eq(PdSkuBarcode::getBarcodeId, target.getBarcodeId())
                .eq(PdSkuBarcode::getOrgId, target.getOrgId()).eq(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.ENABLED.getValue())
                .set(PdSkuBarcode::getIsPrimary, YesNoEnum.YES.getValue())
                .set(PdSkuBarcode::getPrimaryGuardKey, primaryGuardKey(target.getSkuPdId(), target.getOrgId())));
    }

    /**
     * 条码启用状态切换：按当前状态取反，仅修改状态与停用审计字段，不影响备注。
     * 停用原因不强制；停用时按既有规则清除主码；并发冲突由条件更新兜底，已达目标状态幂等成功。
     *
     * @param req 启用状态切换请求
     * @return 切换结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> enableStatus(PdBarcodeEnableStatusReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        PdSkuBarcode old = getOwn(req.getBarcodeId(), user.getOrgId());
        if (old == null) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_NOT_FOUND);
        }
        // 取反：当前启用则停用（原因不强制），当前停用则重新启用
        if (Objects.equals(PdBarcodeStatusEnum.ENABLED.getValue(), old.getStatus())) {
            return applyDisable(old, null, user);
        }
        return applyEnable(old, user);
    }

    /**
     * 产品条码打印列表分页：按产品或 SKU 范围返回启用、主条码（不限来源，厂家条码与系统生成条码均可打印）。
     */
    public BaseResult<Page<PdBarcodePrintListRespVo>> printList(PdBarcodePrintListReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (invalidPrintScope(req)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Page<PdSkuBarcode> raw = page(
                new Page<>(safePageNum(req.getPageNum()), safePageSize(req.getPageSize())),
                buildPrintListQuery(req, user.getOrgId()));
        if (raw.getTotal() == 0) {
            return BaseResult.ofFail(ProductErrorCode.PD_BARCODE_PRINT_SCOPE_EMPTY);
        }
        Page<PdBarcodePrintListRespVo> result = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        result.setRecords(toPrintListRows(raw.getRecords()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 产品条码打印 PDF 全量数据：与打印列表同条件（启用、主条码，不限来源），不分页取全部勾选范围。
     * <p>PDF 下载无 BaseResult 包装，入参非法或范围为空时直接抛业务异常。</p>
     *
     * @param req 打印范围请求（spuIds / skuPdIds 二选一，分页参数忽略）
     * @return 打印行集合，顺序与打印列表一致
     */
    public List<PdBarcodePrintListRespVo> listPrintBarcodes(PdBarcodePrintListReqVo req) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (invalidPrintScope(req)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<PdSkuBarcode> records = list(buildPrintListQuery(req, user.getOrgId()));
        if (records.isEmpty()) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_PRINT_SCOPE_EMPTY);
        }
        return toPrintListRows(records);
    }

    /**
     * 下载产品条码标签 PDF：标签从上到下为 条码图片 → 条码号 → 产品名称 → SKU编码。
     * <p>数据范围与打印列表完全一致（当前组织 + 启用 + 主条码，不限来源），
     * 条码图片按码制渲染（1 EAN-13、2 ITF-14、3 CODE128），标签间虚线分隔、
     * 按剩余空间动态分页铺满整页（面向一卷条码专用纸连续打印）；
     * 名称行不做长度限制，超长由 PDF 在标签宽度内自动换行。</p>
     *
     * @param req      打印范围请求（spuIds / skuPdIds 二选一，分页参数忽略）
     * @param response HTTP 响应
     */
    public void downloadPrintPdf(PdBarcodePrintListReqVo req, HttpServletResponse response) {
        // 1. 全量查询打印数据（入参非法或范围为空时抛业务异常，未写响应头可正常返回错误 JSON）
        List<PdBarcodePrintListRespVo> rows = listPrintBarcodes(req);
        log.info("产品条码标签PDF下载: 条码数量={}", rows.size());

        // 2. 组装标签行：条码内容 + 码制 + 名称文本行（产品名称、SKU编码两行，原样输出）
        List<BarcodeLabelRow> labelRows = new ArrayList<>(rows.size());
        for (PdBarcodePrintListRespVo row : rows) {
            BarcodeLabelRow labelRow = new BarcodeLabelRow();
            labelRow.setBarcodeContent(row.getBarcode());
            labelRow.setBarcodeFormat(toZxingFormat(row.getSymbology()));
            List<String> nameLines = new ArrayList<>(2);
            if (StrUtil.isNotBlank(row.getProductName())) {
                nameLines.add(row.getProductName());
            }
            if (StrUtil.isNotBlank(row.getSkuPdCode())) {
                nameLines.add(row.getSkuPdCode());
            }
            labelRow.setNameLines(nameLines);
            labelRows.add(labelRow);
        }

        // 3. 渲染 PDF 并写入响应流
        BarcodeLabelPdfUtil.writeLabelPdf(response, PDF_FILE_NAME, labelRows);
        log.info("产品条码标签PDF下载完成: 条码数量={}", rows.size());
    }

    /**
     * 码制映射为 zxing 条码格式，未知码制回退 CODE_128。
     */
    private BarcodeFormat toZxingFormat(Integer symbology) {
        PdBarcodeSymbologyEnum symbologyEnum = PdBarcodeSymbologyEnum.of(symbology);
        if (symbologyEnum == null) {
            return BarcodeFormat.CODE_128;
        }
        return switch (symbologyEnum) {
            case EAN13 -> BarcodeFormat.EAN_13;
            case ITF14 -> BarcodeFormat.ITF;
            case CODE128 -> BarcodeFormat.CODE_128;
        };
    }

    /**
     * 打印范围校验：spuIds 与 skuPdIds 必须二选一，且 ID 非空非零不重复。
     */
    private boolean invalidPrintScope(PdBarcodePrintListReqVo req) {
        boolean hasSpuIds = req.getSpuIds() != null && !req.getSpuIds().isEmpty();
        boolean hasSkuPdIds = req.getSkuPdIds() != null && !req.getSkuPdIds().isEmpty();
        return hasSpuIds == hasSkuPdIds
                || (hasSpuIds && invalidPrintIds(req.getSpuIds()))
                || (hasSkuPdIds && invalidPrintIds(req.getSkuPdIds()));
    }

    /**
     * 构建打印数据查询条件：当前组织 + 启用 + 主条码（不限来源，厂家条码与系统生成条码均可打印），按产品/SKU 范围过滤。
     */
    private LambdaQueryWrapper<PdSkuBarcode> buildPrintListQuery(PdBarcodePrintListReqVo req, Long orgId) {
        LambdaQueryWrapper<PdSkuBarcode> queryWrapper = new LambdaQueryWrapper<PdSkuBarcode>()
                .eq(PdSkuBarcode::getOrgId, orgId)
                .eq(PdSkuBarcode::getStatus, PdBarcodeStatusEnum.ENABLED.getValue())
                .eq(PdSkuBarcode::getIsPrimary, YesNoEnum.YES.getValue());
        if (req.getSpuIds() != null && !req.getSpuIds().isEmpty()) {
            queryWrapper.in(PdSkuBarcode::getPdId, req.getSpuIds());
        } else {
            queryWrapper.in(PdSkuBarcode::getSkuPdId, req.getSkuPdIds());
        }
        queryWrapper.orderByAsc(PdSkuBarcode::getPdId)
                .orderByAsc(PdSkuBarcode::getSkuPdId)
                .orderByAsc(PdSkuBarcode::getBarcodeId);
        return queryWrapper;
    }

    /**
     * 组装打印行：批量取产品中文名与 SKU 编码后映射为打印列表 VO。
     */
    private List<PdBarcodePrintListRespVo> toPrintListRows(List<PdSkuBarcode> records) {
        Map<Long, String> names = pdInfoSpuService.listByIds(
                        records.stream().map(PdSkuBarcode::getPdId).distinct().toList())
                .stream().collect(Collectors.toMap(PdInfoSpu::getPdId, PdInfoSpu::getPdCnName, (a, b) -> a));
        Map<Long, String> skuPdCodes = pdInfoSkuService.listByIds(
                        records.stream().map(PdSkuBarcode::getSkuPdId).distinct().toList())
                .stream().collect(Collectors.toMap(PdInfoSku::getSkuPdId, PdInfoSku::getSkuPdCode, (a, b) -> a));
        return records.stream().map(item -> {
            PdBarcodePrintListRespVo vo = new PdBarcodePrintListRespVo();
            vo.setBarcodeId(item.getBarcodeId());
            vo.setBarcode(item.getBarcode());
            vo.setSymbology(item.getSymbology());
            vo.setPdId(item.getPdId());
            vo.setSkuPdCode(skuPdCodes.get(item.getSkuPdId()));
            vo.setProductName(names.get(item.getPdId()));
            return vo;
        }).toList();
    }

    private PdInfoSku requireSku(Long skuPdId, Long orgId) {
        PdInfoSku sku = pdInfoSkuService.getById(skuPdId);
        if (sku == null || !Objects.equals(orgId, sku.getOrgId()) || sku.getIsEnabled() == null) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_SKU_NOT_FOUND);
        }
        return sku;
    }

    private PdPackage requirePackage(Long packageId, PdInfoSku sku) {
        PdPackage pack = pdPackageService.getById(packageId);
        if (pack == null || !Objects.equals(PdSpuSkuEnum.SKU.getType(), pack.getRelatedType())
                || !Objects.equals(sku.getSkuPdId(), pack.getPdId())) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_PACKAGE_NOT_FOUND);
        }
        if (pack.getPackageCount() == null || pack.getPackageCount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_PACKAGE_RATE_INVALID);
        }
        return pack;
    }

    private PdSkuBarcode getOwn(Long id, Long orgId) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<PdSkuBarcode>()
                .eq(PdSkuBarcode::getBarcodeId, id)
                .eq(PdSkuBarcode::getOrgId, orgId));
    }

    private void validateBarcode(String barcode, Integer symbology) {
        PdBarcodeSymbologyEnum symbologyEnum = PdBarcodeSymbologyEnum.of(symbology);
        if (symbologyEnum == null || !symbologyEnum.accepts(barcode == null ? null : barcode.strip())) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_FORMAT_INVALID);
        }
    }

    private String symbologyName(Integer value) {
        PdBarcodeSymbologyEnum e = PdBarcodeSymbologyEnum.of(value);
        return e == null ? null : e.getLabel();
    }

    private String sourceName(Integer value) {
        return Arrays.stream(PdBarcodeSourceTypeEnum.values())
                .filter(item -> Objects.equals(item.getValue(), value))
                .map(PdBarcodeSourceTypeEnum::getLabel)
                .findFirst()
                .orElse(null);
    }

    private String normalizeRemark(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String result = value.strip();
        if (result.length() > 100) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_FORMAT_INVALID);
        }
        return result;
    }

    private int safePageNum(Integer value) {
        return value == null || value < 1 ? 1 : value;
    }

    private int safePageSize(Integer value) {
        if (value == null) {
            return 20;
        }
        if (value < 1 || value > 200) {
            throw new ServiceException(ProductErrorCode.PD_BARCODE_FORMAT_INVALID);
        }
        return value;
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private boolean invalidPrintIds(List<Long> ids) {
        return ids.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))
                || ids.stream().distinct().count() != ids.size();
    }

    private String primaryGuardKey(Long skuPdId, Long orgId) {
        return orgId + ":" + skuPdId;
    }
}
