package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.hutool.core.text.CharSequenceUtil.isBlank;
import static cn.hutool.core.text.CharSequenceUtil.toUnderlineCase;

/**
 * 采购询价单信息表(InqPurInquirySheet)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqPurInquiryPartialService extends ServiceImpl<InqPurInquirySheetMapper, InqPurInquirySheet> {
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private InqInquiryDataMapper inquiryDataMapper;
    @Resource
    private InqPurInquirySheetPermissionQueryService inquiryAccessService;

    public BaseResult<Object> recommendQuotationBaseCheck(InqPurInquiryProductQuotation quotation) {
        if (quotation == null) {
            return BaseResult.ofFail(InqErrorCode.E92001);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(quotation.getInquiryId());
        Long checkProductId = quotation.getPdInfoId();
        if (Objects.equals(quotation.getSpuPdType(), PdSpuSkuEnum.SKU.getType())) {
            InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(quotation.getPdInfoId());
            if (Objects.isNull(recommend)) {
                return BaseResult.ofFail(InqErrorCode.E92054);
            }
            checkProductId = recommend.getInquiryProductId();
        }
        BaseResult<Object> checkResult = inqPurInquirySheetService.pdOperateCheck(user, sheet, checkProductId);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode());
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> recommendQuotationCheck(Long quotationId) {
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationService.getById(quotationId);
        BaseResult<Object> checkResult = recommendQuotationBaseCheck(quotation);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        if (Boolean.TRUE.equals(quotation.getIsRecommendQuotation())) {
            return BaseResult.ofSuccess();
        }
        List<Long> pdInfoIds = new ArrayList<>();
        pdInfoIds.add(quotation.getPdInfoId());
        List<InqPurInquiryProductQuotation> quotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIds)
                        .ne(InqPurInquiryProductQuotation::getId, quotationId)
        );
        if (quotations.stream().anyMatch(InqPurInquiryProductQuotation::getIsRecommendQuotation)) {
            return BaseResult.ofSuccess(true);
        }
        return BaseResult.ofSuccess();
    }

    @InqAggregateWrite(quotations = "#p0")
    public BaseResult<Object> recommendQuotation(Long quotationId) {
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationService.getById(quotationId);
        BaseResult<Object> checkResult = recommendQuotationBaseCheck(quotation);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        if (Boolean.TRUE.equals(quotation.getIsRecommendQuotation())) {
            quotation.setIsRecommendQuotation(false);
            inqPurInquiryProductQuotationService.updateById(quotation);
            return BaseResult.ofSuccess();
        }
        List<Long> pdInfoIds = new ArrayList<>();
        pdInfoIds.add(quotation.getPdInfoId());
        List<InqPurInquiryProductQuotation> quotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIds)
                        .ne(InqPurInquiryProductQuotation::getId, quotationId)
        );
        if (CollUtil.isNotEmpty(quotations)) {
            List<Long> ids = quotations.stream().map(InqPurInquiryProductQuotation::getId).toList();
            inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                    .set(InqPurInquiryProductQuotation::getIsRecommendQuotation, false)
                    .in(InqPurInquiryProductQuotation::getId, ids)
                    .ne(InqPurInquiryProductQuotation::getId, quotationId));
        }
        quotation.setIsRecommendQuotation(true);
        inqPurInquiryProductQuotationService.updateById(quotation);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改报价信息
     *
     * @param partialVo 报价信息
     * @return
     */
    @FieldChangeLog(entityName = "InqPurInquiryProductQuotation", entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqPurInquiryProductQuotation.editQuotationField")
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(quotations = "#p0.id", purchase = "#p0.fieldMap['inquiryId']",
            allowPersonalReference = true)
    public BaseResult<Object> editQuotationField(EditPartialVo partialVo) {
        // 1. 仅新建允许传定位字段，数字与字符串ID使用同一解析规则。
        Map<String, Object> fields = new HashMap<>(partialVo.getFieldMap());
        Long id = partialVo.getId();
        boolean isNewQuotation = id == null;
        if (id == null) {
            Long inquiryId = parseId(fields.remove("inquiryId"));
            Long productId = parseId(fields.remove("pdInfoId"));
            Object type = fields.remove("spuPdType");
            long parsedType = type == null ? PdSpuSkuEnum.SPU.getType() : parseId(type);
            if (parsedType != PdSpuSkuEnum.SPU.getType() && parsedType != PdSpuSkuEnum.SKU.getType()) {
                throw new ServiceException(InqErrorCode.E92100);
            }
            int productType = Math.toIntExact(parsedType);
            BaseResult<InqPurInquiryProductQuotation> added = inqPurInquirySheetService.addQuotation(inquiryId, productId, productType);
            if (!added.isSuccess()) {
                throw new ServiceException(added.errorCode(), added.getArgs());
            }
            id = added.getData().getId();
        }
        InqPurInquiryProductQuotation original = inqPurInquiryProductQuotationService.getById(id);
        if (original == null) {
            throw new ServiceException(InqErrorCode.E92012);
        }
        InqPurInquirySheet sheet = getById(original.getInquiryId());
        if (sheet != null && Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                && !Objects.equals(original.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        inquiryAccessService.requireEdit(sheet, original);
        // 2. 合成本次报价最终态，并恢复供货商、数量、单位的重复校验。
        // 行已被他人认领且当前人无直改权：不做任何修改，返回 isForked=true 交给前端处理
        // （前端按本地快照判断该行是否系统生成：是则二次提交 id=null 新增自己的行；否则提示无权限）
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(original.getPurchaseQuoterId())
                && !inqPurInquirySheetService.canDirectEditQuotation(original, user)) {
            InqPurInquiryProductQuotation forked = new InqPurInquiryProductQuotation();
            forked.setId(original.getId());
            forked.setIsForked(true);
            return BaseResult.ofSuccess(forked);
        }
        // ===== 供货商/数量/单位：三者均有值才校验重复（同供货商不同数量允许新增） =====
        String supplierFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getSupplierId);
        String skuFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getSkuPdId);
        String pdNumberFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getPdNumber);
        String unitFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getMeterUnitName);
        String validityFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getQuotationValidity);
        String factoryNoFieldName = ColumnUtil.getFieldName(InqPurInquiryProductQuotation::getFactoryProductNo);
        boolean supplierFieldChanged = fields.containsKey(supplierFieldName);
        boolean duplicateFieldsTouched = supplierFieldChanged
                || fields.containsKey(pdNumberFieldName)
                || fields.containsKey(unitFieldName);
        InqPurInquiryProductQuotation updated = applyQuotationFields(original, fields);
        boolean supplierChanged = !Objects.equals(original.getSupplierId(), updated.getSupplierId());
        boolean skuChanged = !Objects.equals(original.getSkuPdId(), updated.getSkuPdId());
        if (duplicateFieldsTouched) {
            // 按产品锁定全部报价行，避免并发编辑同一产品时重复校验漏判。
            inqPurInquiryProductQuotationService.list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                    .select(InqPurInquiryProductQuotation::getId)
                    .eq(InqPurInquiryProductQuotation::getPdInfoId, original.getPdInfoId())
                    .orderByAsc(InqPurInquiryProductQuotation::getId)
                    .last("FOR UPDATE"));
            inqPurInquiryProductQuotationService.checkSupplierId(updated.getSupplierId(), updated.getPdInfoId(), id,
                    updated.getPdNumber(), updated.getMeterUnitName());
        }
        if (supplierChanged && Objects.isNull(updated.getSupplierId())) {
            if (!fields.containsKey(validityFieldName)) {
                fields.put(validityFieldName, null);
            }
            if (!fields.containsKey(factoryNoFieldName)) {
                fields.put(factoryNoFieldName, null);
            }
        } else if ((isNewQuotation || supplierChanged) && Objects.nonNull(updated.getSupplierId())) {
            fillFieldsFromSameSupplierQuotation(fields, original, updated.getSupplierId(),
                    validityFieldName, factoryNoFieldName);
        }
        updated = applyQuotationFields(original, fields);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 手动新增单编辑页只保存报价资料，不在普通即时保存时认领正式报价人；正式报价仍由报价入口统一认领。
        if (original.getPurchaseQuoterId() == null
                && !Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            updated.setPurchaseQuoterId(simpleUser.getUserId());
            updated.setPurchaseQuoterName(simpleUser.getRealName());
        }
        if (supplierChanged || skuChanged) {
            if (supplierChanged && original.getSupplierId() != null) {
                inqPurInquirySheetService.deleteQuotationRelatedDataByQuotationIds(List.of(id));
            }
            updated.setPrintPackageId(null);
        }
        inquiryDataMapper.updateQuotations(List.of(updated));
        if (supplierFieldChanged || fields.containsKey(skuFieldName)) {
            fillSameSupplierSku(original, updated.getSupplierId(), fields.containsKey(skuFieldName) ? id : null);
        }
        boolean skuExplicitlySet = fields.containsKey(skuFieldName) && Objects.nonNull(updated.getSkuPdId());
        if ((isNewQuotation || supplierChanged) && Objects.nonNull(updated.getSupplierId())
                && !skuExplicitlySet) {
            fillCurrentQuotationSku(id, updated.getSupplierId());
        }
        if (fields.containsKey(validityFieldName) || fields.containsKey(factoryNoFieldName)) {
            syncSameSupplierQuotationFields(updated, updated.getSupplierId(), fields.containsKey(validityFieldName),
                    fields.containsKey(factoryNoFieldName));
        }
        // 报价行已生成真实主键后，复用原 SKU 附件入口完成归属校验和关联。
        if (partialVo.getFileReq() != null) {
            BizFileReq fileReq = partialVo.getFileReq();
            fileReq.setObjId(id);
            fileReq.setObjType(FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());
            BaseResult<Object> fileResult = inqPurInquirySheetService.uploadSkuAttachment(List.of(fileReq));
            if (!fileResult.isSuccess()) {
                throw new ServiceException(fileResult.errorCode(), fileResult.getArgs());
            }
        }
        // 3. 历史由外层最终态统一收尾，响应仅保留客户端需要的报价身份。
        if (!Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                && Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(sheet, SecurityUtil.getUser().getOriginalUser(),
                    quotationProductName(original), InqChatGroupMessageService.QUOTATION_CHAT_MESSAGE);
        }
        return BaseResult.ofSuccess(inqPurInquiryProductQuotationService.getById(id));
    }

    private InqPurInquiryProductQuotation applyQuotationFields(InqPurInquiryProductQuotation original, Map<String, Object> fields) {
        try {
            JSONObject values = (JSONObject) JSON.toJSON(original);
            values.putAll(fields);
            return values.toJavaObject(InqPurInquiryProductQuotation.class);
        } catch (JSONException | IllegalArgumentException exception) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    private Long parseId(Object value) {
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException exception) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    private String quotationProductName(InqPurInquiryProductQuotation quotation) {
        if (Objects.equals(quotation.getSpuPdType(), PdSpuSkuEnum.SKU.getType())) {
            InqPurInquiryProductSpuRecommend row = inqPurInquiryProductSpuRecommendService.getById(quotation.getPdInfoId());
            return row == null ? "" : row.getCodeName();
        }
        InqSaleInquiryProductSpu row = inqPurInquiryProductSpuService.getById(quotation.getPdInfoId());
        return row == null ? "" : row.getCodeName();
    }

    /**
     * 相同供货商报价行回填sku信息：按各报价行所属产品的pdId+供货商匹配产品档案sku后批量回填
     *
     * @param quotation 当前报价行（取询价单id）
     * @param supplierId 本次绑定的供货商id
     * @param excludeId 已显式指定sku的报价行id，不参与回填
     */
    private void fillSameSupplierSku(InqPurInquiryProductQuotation quotation, Long supplierId, Long excludeId) {
        if (Objects.isNull(supplierId)) {
            return;
        }
        List<InqPurInquiryProductQuotation> sameSupplierQuotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .eq(InqPurInquiryProductQuotation::getInquiryId, quotation.getInquiryId())
                        .eq(InqPurInquiryProductQuotation::getSupplierId, supplierId)
                        .ne(Objects.nonNull(excludeId), InqPurInquiryProductQuotation::getId, excludeId));
        if (CollUtil.isEmpty(sameSupplierQuotations)) {
            return;
        }
        Map<Long, Long> pdInfoIdMap = getPdIdByQuotations(sameSupplierQuotations);
        if (CollUtil.isEmpty(pdInfoIdMap)) {
            return;
        }
        List<PdInfoSku> skus = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                .in(PdInfoSku::getPdId, pdInfoIdMap.values().stream().distinct().toList())
                .eq(PdInfoSku::getSupplierId, supplierId));
        if (CollUtil.isEmpty(skus)) {
            return;
        }
        Map<Long, PdInfoSku> skuPdIdMap = skus.stream()
                .collect(Collectors.toMap(PdInfoSku::getSkuPdId, Function.identity(), (v1, v2) -> v1));
        Map<Long, PdInfoSku> pdIdSkuMap = skus.stream()
                .collect(Collectors.toMap(PdInfoSku::getPdId, Function.identity(), (v1, v2) -> v1));
        Map<Long, List<Long>> quotationIdsBySku = new HashMap<>();
        for (InqPurInquiryProductQuotation item : sameSupplierQuotations) {
            Long pdId = pdInfoIdMap.get(item.getPdInfoId());
            PdInfoSku sku = Objects.isNull(pdId) ? null : pdIdSkuMap.get(pdId);
            if (Objects.isNull(sku)
                    || (Objects.equals(sku.getSkuPdId(), item.getSkuPdId())
                    && Objects.equals(sku.getSkuPdCode(), item.getSkuPdCode()))) {
                continue;
            }
            quotationIdsBySku.computeIfAbsent(sku.getSkuPdId(), key -> new ArrayList<>()).add(item.getId());
        }
        quotationIdsBySku.forEach((skuPdId, quotationIds) -> {
            PdInfoSku sku = skuPdIdMap.get(skuPdId);
            inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                    .in(InqPurInquiryProductQuotation::getId, quotationIds)
                    .set(InqPurInquiryProductQuotation::getSkuPdId, sku.getSkuPdId())
                    .set(InqPurInquiryProductQuotation::getSkuPdCode, sku.getSkuPdCode())
                    .set(InqPurInquiryProductQuotation::getPrintPackageId, null));
        });
    }

    /**
     * 报价行所属产品pdId映射：key=pdInfoId；未建档产品不返回
     */
    private Map<Long, Long> getPdIdByQuotations(List<InqPurInquiryProductQuotation> quotations) {
        Map<Long, Long> pdIdMap = new HashMap<>();
        List<Long> inquiryProductIds = quotations.stream()
                .filter(item -> !Objects.equals(item.getSpuPdType(), 1))
                .map(InqPurInquiryProductQuotation::getPdInfoId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isNotEmpty(inquiryProductIds)) {
            inqPurInquiryProductSpuService.list(new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                            .select(InqSaleInquiryProductSpu::getInquiryProductId, InqSaleInquiryProductSpu::getPdId)
                            .in(InqSaleInquiryProductSpu::getInquiryProductId, inquiryProductIds))
                    .stream()
                    .filter(spu -> Objects.nonNull(spu.getPdId()))
                    .forEach(spu -> pdIdMap.put(spu.getInquiryProductId(), spu.getPdId()));
        }
        List<Long> recommendIds = quotations.stream()
                .filter(item -> Objects.equals(item.getSpuPdType(), 1))
                .map(InqPurInquiryProductQuotation::getPdInfoId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isNotEmpty(recommendIds)) {
            inqPurInquiryProductSpuRecommendService.listByIds(recommendIds).stream()
                    .filter(recommend -> Objects.nonNull(recommend.getPdId()))
                    .forEach(recommend -> pdIdMap.put(recommend.getId(), recommend.getPdId()));
        }
        return pdIdMap;
    }

    /**
     * 新增报价行/换供货商回填：从同产品同供货商的最新报价行取报价有效期/工厂货号，
     * 仅在fieldMap未携带对应字段时补充；来源行无值则置空（换供货商时清掉旧供货商的遗留值）
     */
    private void fillFieldsFromSameSupplierQuotation(Map<String, Object> fieldMap,
                                                     InqPurInquiryProductQuotation newQuotation, Long supplierId,
                                                     String validityFieldName, String factoryNoFieldName) {
        List<InqPurInquiryProductQuotation> sameSupplierQuotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .eq(InqPurInquiryProductQuotation::getInquiryId, newQuotation.getInquiryId())
                        .eq(InqPurInquiryProductQuotation::getPdInfoId, newQuotation.getPdInfoId())
                        .eq(InqPurInquiryProductQuotation::getSpuPdType, newQuotation.getSpuPdType())
                        .eq(InqPurInquiryProductQuotation::getSupplierId, supplierId)
                        .ne(InqPurInquiryProductQuotation::getId, newQuotation.getId())
                        .orderByDesc(InqPurInquiryProductQuotation::getId));
        if (CollUtil.isEmpty(sameSupplierQuotations)) {
            if (!fieldMap.containsKey(validityFieldName)) {
                fieldMap.put(validityFieldName, null);
            }
            if (!fieldMap.containsKey(factoryNoFieldName)) {
                fieldMap.put(factoryNoFieldName, null);
            }
            return;
        }
        if (!fieldMap.containsKey(validityFieldName)) {
            fieldMap.put(validityFieldName, sameSupplierQuotations.stream()
                    .map(InqPurInquiryProductQuotation::getQuotationValidity)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null));
        }
        if (!fieldMap.containsKey(factoryNoFieldName)) {
            fieldMap.put(factoryNoFieldName, sameSupplierQuotations.stream()
                    .map(InqPurInquiryProductQuotation::getFactoryProductNo)
                    .filter(value -> !isBlank(value))
                    .findFirst()
                    .orElse(null));
        }
    }

    /**
     * 当前行sku回填：按当前行所属产品的pdId+供货商匹配产品档案sku后回填，并重置默认打印包装
     */
    private void fillCurrentQuotationSku(Long quotationId, Long supplierId) {
        InqPurInquiryProductQuotation latestQuotation = inqPurInquiryProductQuotationService.getById(quotationId);
        if (Objects.isNull(latestQuotation)) {
            return;
        }
        Map<Long, Long> pdIdMap = getPdIdByQuotations(Collections.singletonList(latestQuotation));
        Long pdId = pdIdMap.get(latestQuotation.getPdInfoId());
        if (Objects.isNull(pdId)) {
            return;
        }
        PdInfoSku sku = pdInfoSkuService.getOne(new LambdaQueryWrapper<PdInfoSku>()
                .eq(PdInfoSku::getPdId, pdId)
                .eq(PdInfoSku::getSupplierId, supplierId), false);
        if (Objects.isNull(sku)) {
            return;
        }
        inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .eq(InqPurInquiryProductQuotation::getId, quotationId)
                .set(InqPurInquiryProductQuotation::getSkuPdId, sku.getSkuPdId())
                .set(InqPurInquiryProductQuotation::getSkuPdCode, sku.getSkuPdCode())
                .set(InqPurInquiryProductQuotation::getPrintPackageId, null));
    }

    /**
     * 同步同产品同供货商其它报价行的报价有效期/工厂货号：以当前行落库后的最新值为准
     */
    private void syncSameSupplierQuotationFields(InqPurInquiryProductQuotation quotation, Long supplierId,
                                                 boolean syncValidity, boolean syncFactoryNo) {
        if (Objects.isNull(supplierId)) {
            return;
        }
        InqPurInquiryProductQuotation latestQuotation = inqPurInquiryProductQuotationService.getById(quotation.getId());
        if (Objects.isNull(latestQuotation)) {
            return;
        }
        List<InqPurInquiryProductQuotation> sameSupplierQuotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .select(InqPurInquiryProductQuotation::getId)
                        .eq(InqPurInquiryProductQuotation::getInquiryId, quotation.getInquiryId())
                        .eq(InqPurInquiryProductQuotation::getPdInfoId, quotation.getPdInfoId())
                        .eq(InqPurInquiryProductQuotation::getSpuPdType, quotation.getSpuPdType())
                        .eq(InqPurInquiryProductQuotation::getSupplierId, supplierId)
                        .ne(InqPurInquiryProductQuotation::getId, quotation.getId()));
        if (CollUtil.isEmpty(sameSupplierQuotations)) {
            return;
        }
        LambdaUpdateWrapper<InqPurInquiryProductQuotation> updateWrapper = new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getId,
                        sameSupplierQuotations.stream().map(InqPurInquiryProductQuotation::getId).toList());
        if (syncValidity) {
            updateWrapper.set(InqPurInquiryProductQuotation::getQuotationValidity, latestQuotation.getQuotationValidity());
        }
        if (syncFactoryNo) {
            updateWrapper.set(InqPurInquiryProductQuotation::getFactoryProductNo, latestQuotation.getFactoryProductNo());
        }
        inqPurInquiryProductQuotationService.update(updateWrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(recommendations = "#p0.id", purchase = "#p0.fieldMap['inquiryId']")
    public BaseResult<Object> editRecommendProductField(EditPartialVo partialVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long id = partialVo.getId();
        InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(id);
        if (Objects.isNull(recommend)) {
            return BaseResult.ofFail(InqErrorCode.E92013);
        }
        InqPurInquirySheet sheet = getById(recommend.getInquiryId());
        BaseResult<Object> checkResult = inqPurInquirySheetService.pdOperateCheck(user, sheet,
                recommend.getInquiryProductId());
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode());
        }
        InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(recommend.getInquiryProductId());
        Map<String, Object> fieldMap = partialVo.getFieldMap();
        String fieldName = ColumnUtil.getFieldName(InqPurInquiryProductSpuRecommend::getPdId);
        if (fieldMap.containsKey(fieldName)) {
            Object pdIdField = fieldMap.get(fieldName);
            Long pdId = Objects.isNull(pdIdField) ? null
                    : (!isBlank(pdIdField.toString()) ? Long.parseLong(pdIdField.toString()) : null);
            if (Objects.equals(inquiryProductSpu.getPdId(), pdId)) {
                throw new ServiceException(InqErrorCode.E92060);
            }
            List<InqPurInquiryProductSpuRecommend> recommends = inqPurInquiryProductSpuRecommendService
                    .listByInquiryProductIds(CollUtil.toList(recommend.getInquiryProductId()));
            if (CollUtil.isNotEmpty(recommends)
                    && recommends.stream().anyMatch(r ->
                    Objects.nonNull(pdId)
                            && Objects.equals(r.getPdId(), pdId)
                    && !Objects.equals(r.getId(), recommend.getId()))) {
                throw new ServiceException(InqErrorCode.E92061);
            }
            if (Objects.nonNull(recommend.getPdId()) && !Objects.equals(recommend.getPdId(),
                    pdId)) {
                inqPurInquirySheetService.deleteQuotationByRecommendId(recommend.getId());
            }
        }
        UpdateWrapper<InqPurInquiryProductSpuRecommend> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq(ColumnUtil.getFieldNameToUnderlineCase(InqPurInquiryProductSpuRecommend::getId), id);
        for (Map.Entry<String, Object> entry : fieldMap.entrySet()) {
            updateWrapper.set(toUnderlineCase(entry.getKey()), entry.getValue());
        }
        inqPurInquiryProductSpuRecommendService.update(updateWrapper);
        if (Objects.equals(recommend.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(sheet, user.getOriginalUser(), recommend.getCodeName(),
                    InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE);
        }
        return BaseResult.ofSuccess(inqPurInquiryProductSpuRecommendService.getById(id));
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(products = "#p0.id", purchase = "#p0.fieldMap['purInquiryId']",
            allowPersonalReference = true)
    public BaseResult<Object>  editInquiryProductField(EditPartialVo partialVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long id = partialVo.getId();
        InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(id);
        if (Objects.isNull(inquiryProductSpu)) {
            return BaseResult.ofFail(InqErrorCode.E92011);
        }
        InqPurInquirySheet sheet = getById(inquiryProductSpu.getPurInquiryId());
        boolean manual = sheet != null
                && Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        if (manual) {
            inquiryAccessService.requirePersonal(sheet);
            if (Objects.equals(sheet.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                return BaseResult.ofFail(InqErrorCode.E92014);
            }
            if (!Objects.equals(inquiryProductSpu.getPurInquiryId(), sheet.getInquiryId())
                    || Objects.equals(inquiryProductSpu.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
                return BaseResult.ofFail(InqErrorCode.E92011);
            }
        } else {
            BaseResult<Object> checkResult = inqPurInquirySheetService.pdOperateCheck(user, sheet, id);
            if (!checkResult.isSuccess()) {
                return BaseResult.ofFailWithArgs(checkResult.errorCode());
            }
        }
        UpdateWrapper<InqSaleInquiryProductSpu> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq(ColumnUtil.getFieldNameToUnderlineCase(InqSaleInquiryProductSpu::getInquiryProductId), id);
        for (Map.Entry<String, Object> entry : partialVo.getFieldMap().entrySet()) {
            updateWrapper.set(toUnderlineCase(entry.getKey()), entry.getValue());
        }
        inqPurInquiryProductSpuService.update(updateWrapper);
        if (!manual) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(sheet, user.getOriginalUser(),
                    inquiryProductSpu.getCodeName(), InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE);
        }
        return BaseResult.ofSuccess(inqPurInquiryProductSpuService.getById(id));
    }

}
