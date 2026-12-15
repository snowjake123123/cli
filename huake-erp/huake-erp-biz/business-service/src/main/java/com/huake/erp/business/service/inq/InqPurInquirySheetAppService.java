package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductQuotationSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSpuRecommendSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPreparedByReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalProductDeleteReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquirySheetPageRespVo;
import com.huake.erp.business.vo.resp.inq.SkuLadderPackingVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserCommonService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购询价单APP一把保存方法集。
 * <p>
 * 基于PC端即时保存逻辑，提供批量原子化保存能力。
 * 核心设计：前置批量校验 -> 批量数据收集 -> 批量数据库操作 -> 状态重算 -> 消息推送，
 * 全程禁止在循环内执行单条SQL，确保高性能。
 * <p>
 * 【参数控制】所有方法参数不超过5个，通过内部上下文类封装。
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqPurInquirySheetAppService {

    // ==================== 依赖注入 ====================

    @Resource
    private InqPurInquiryQueryService inqPurInquiryQueryService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderPriceService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserCommonService sysUserCommonService;
    @Resource
    private InqPurInquirySheetPermissionQueryService permissionQueryService;
    @Resource
    private InqPurInquiryPersonalService personalService;

    /**
     * 查询 SKU 档案的阶梯价及包装信息。
     *
     * @param skuPdId SKU 档案主键
     * @return 阶梯价和包装信息
     */
    public BaseResult<SkuLadderPackingVo> ladderAndPackingBySkuPdId(Long skuPdId) {
        SkuLadderPackingVo skuLadderPackingVo = new SkuLadderPackingVo();
        skuLadderPackingVo.setSkuPdId(skuPdId);
        // 直接返回产品档案数据（pd_price_sku / pd_package related_type=1）
        skuLadderPackingVo.setLadderList(inqPurInquiryQuotationLadderPriceService.listLadderBySkuPdId(skuPdId));
        skuLadderPackingVo.setPackageList(inqPurInquiryQuotationPackageService.listPackageBySkuPdId(skuPdId));
        return BaseResult.ofSuccess(skuLadderPackingVo);
    }

    /**
     * APP采购询价单一把保存。
     * <p>
     * 【事务边界】整单数据在一个事务内原子完成，任一环节失败全量回滚。
     * <p>
     * 【执行顺序】
     * 1. 基础信息获取与前置批量校验
     * 2. 保存参与人（复用PC端 editParticipants）
     * 3. 收集所有报价操作（新增/更新/删除/阶梯价/包装），同步收集supplierId变化
     * 4. 处理supplierId变化的报价：删除原阶梯价/包装/附件
     * 5. 已报价报价：保存历史记录，收集QUOTATION类型消息产品名（需求6）
     * 6. 批量处理报价（新增/更新/删除），批量处理阶梯价/包装（全量覆盖）
     * 7. 批量更新询价产品字段（pdId不为空的产品跳过），收集PRODUCT类型消息产品名（需求1）
     * 8. 批量保存推荐产品（校验存在性，处理pdId变化级联删除），收集PRODUCT类型消息产品名（需求2/3）
     * 9. 批量更新产品报价状态
     * 10. 重算单据报价状态（复用PC端 updateQuoteStatus）
     * 11. 文件处理
     * 12. 统一推送两种类型的聊天消息（QUOTATION + PRODUCT，文件处理完成后推送）
     *
     * @param id     采购询价单ID
     * @param saveVo APP保存入参
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0", allowQuotationDelete = true,
            allowPersonalReference = true, allowPreparedByChange = true)
    public BaseResult<Object> edit(Long id, InqPurInquiryAppSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 获取采购询价单并校验
        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(id);
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (Objects.equals(sheet.getSheetStatus(), BizInquiryStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MIGRATED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92072);
        }
        boolean personal = Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());

        // 1. 前置批量校验
        if (!personal && CollUtil.isNotEmpty(saveVo.getAddProductList())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        Set<String> editableProducts = permissionQueryService.validateAppSave(sheet, saveVo);
        validateAppSave(id, saveVo, user);
        if (personal && saveVo.getPreparedBy() != null
                && !Objects.equals(sheet.getPreparedBy(), saveVo.getPreparedBy())) {
            InqPurInquiryPreparedByReqVo preparedByRequest = new InqPurInquiryPreparedByReqVo();
            preparedByRequest.setPurInquiryId(id);
            preparedByRequest.setPreparedBy(saveVo.getPreparedBy());
            personalService.editPreparedBy(preparedByRequest);
        }
        deleteManualProducts(id, saveVo, personal);
        if (personal) {
            personalService.replaceAppProducts(sheet, saveVo.getProductReqVoList());
        }
        if (CollUtil.isNotEmpty(saveVo.getAddProductList())) {
            personalService.addAppProducts(sheet, saveVo.getAddProductList());
        }

        // 2. 保存参与人
        if (!personal && Objects.nonNull(saveVo.getPersonReqVo())) {
            saveVo.getPersonReqVo().setPurInquiryId(id);
            inqPurInquirySheetService.editParticipants(saveVo.getPersonReqVo());
        }

        // 3. 收集报价操作数据（通过上下文类封装）
        QuotationCollector collector = new QuotationCollector();
        collectQuotationOps(saveVo, id, user, collector);
        if (personal) {
            // 手动新增单保留局部修改语义，并校验档案引用；不认领报价人或形成正式报价。
            preparePersonalQuotations(saveVo, collector);
        }

        // 4. 处理supplierId变化的报价（需求5）
        collector.getChangedSupplierQuotationIds().addAll(handleSupplierIdChange(collector.getUpdateQuotations()));

        // 5. 已报价报价：保存历史记录，收集QUOTATION类型消息产品名（需求6）
        if (!personal && CollUtil.isNotEmpty(collector.getUpdateQuotations())) {
            processQuotedQuotationChanges(collector.getUpdateQuotations(), collector);
        }

        // 推荐换档案先清旧报价，再新增本次报价，避免刚写入的新报价被级联清掉。
        if (!personal) {
            batchSaveRecommendProducts(saveVo, id, user, collector, editableProducts);
        }

        // 6. 批量处理报价（通过上下文类封装）
        batchProcessQuotations(collector, personal);

        // 7. 更新询价产品（pdId不为空的不更新，需求1），收集PRODUCT类型消息产品名
        if (CollUtil.isNotEmpty(saveVo.getProductReqVoList())) {
            batchUpdateInquiryProducts(saveVo.getProductReqVoList(), collector, editableProducts, personal);
        }

        // 9. 更新产品报价状态
        if (!personal && CollUtil.isNotEmpty(collector.getAffectedProductIds())) {
            batchUpdateProductQuoteStatus(collector.getAffectedProductIds(), id);
        }

        // 10. 重算单据报价状态
        if (!personal) {
            inqPurInquirySheetService.updateQuoteStatus(id, sheet.getSourceOrderId());
        }

        // 11. 文件处理
        processFileRelations(saveVo.getProductReqVoList());

        // 12. 统一推送两种类型的聊天消息（文件处理完成后）
        if (!personal) {
            pushAllMessages(collector, sheet, user);
        }

        log.info("APP采购询价单一把保存完成, inquiryId={}, userId={}", id, user.getUserId());
        return BaseResult.ofSuccess();
    }

    /**
     * 仅手动新增单支持显式删除普通卡，复用原删除服务并加入整单保存事务。
     *
     * @param inquiryId 当前采购询价单主键
     * @param request   APP整单保存参数
     * @param personal  是否手动新增单
     */
    private void deleteManualProducts(Long inquiryId, InqPurInquiryAppSaveVo request, boolean personal) {
        if (CollUtil.isEmpty(request.getDeleteProductIds())) {
            return;
        }
        if (!personal) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        Set<Long> deletedIds = new HashSet<>(request.getDeleteProductIds());
        if (CollUtil.isNotEmpty(request.getProductReqVoList()) && request.getProductReqVoList().stream()
                .anyMatch(product -> deletedIds.contains(product.getInquiryProductId()))) {
            // 不允许同一产品卡既删除又修改，避免级联清理后重新写入报价或文件关联。
            throw new ServiceException(InqErrorCode.E92100);
        }
        InqPurInquiryPersonalProductDeleteReqVo deletion = new InqPurInquiryPersonalProductDeleteReqVo();
        deletion.setInquiryId(inquiryId);
        deletion.setProductIds(request.getDeleteProductIds());
        personalService.deleteProducts(deletion);
    }

    /**
     * 手动单报价修改沿用 APP 的非空字段更新语义，并从档案读取可信快照。
     *
     * @param request   APP保存参数
     * @param collector 当前请求收集的报价操作
     */
    private void preparePersonalQuotations(InqPurInquiryAppSaveVo request, QuotationCollector collector) {
        if (!collector.getUpdateQuotations().isEmpty()) {
            Map<Long, InqPurInquiryProductQuotation> originals = inqPurInquiryProductQuotationService
                    .listByIds(collector.getUpdateQuotations().stream().map(InqPurInquiryProductQuotation::getId).toList()).stream()
                    .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
            List<InqPurInquiryProductQuotation> merged = new ArrayList<>();
            for (InqPurInquiryProductQuotation update : collector.getUpdateQuotations()) {
                InqPurInquiryProductQuotation original = originals.get(update.getId());
                if (original == null || original.getPurchaseQuoterId() != null
                        || !Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())) {
                    throw new ServiceException(InqErrorCode.E92097);
                }
                BeanUtil.copyProperties(update, original, CopyOptions.create().ignoreNullValue());
                merged.add(original);
            }
            collector.getUpdateQuotations().clear();
            collector.getUpdateQuotations().addAll(merged);
        }
        List<InqPurInquiryProductQuotation> quotations = new ArrayList<>(collector.getAddQuotations());
        quotations.addAll(collector.getUpdateQuotations());
        List<Long> productIds = request.getProductReqVoList() == null ? List.of() : request.getProductReqVoList().stream()
                .map(InqPurInquiryAppProductSaveVo::getInquiryProductId).toList();
        List<InqSaleInquiryProductSpu> products = productIds.isEmpty() ? List.of() : inqPurInquiryProductSpuService.listByIds(productIds);
        personalService.prepareManualQuotations(products, quotations);
    }

    /**
     * 前置批量校验：权限 + 数据合法性。
     *
     * @param inquiryId 采购询价单ID
     * @param saveVo    保存入参
     * @param user      当前用户
     */
    private void validateAppSave(Long inquiryId, InqPurInquiryAppSaveVo saveVo,
                                 SecurityUserInfo user) {
        if (CollUtil.isEmpty(saveVo.getProductReqVoList())) {
            return;
        }
        // 询价产品存在性校验
        List<Long> inquiryProductIds = saveVo.getProductReqVoList().stream()
                .map(InqPurInquiryAppProductSaveVo::getInquiryProductId)
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(inquiryProductIds)) {
            throw new ServiceException(InqErrorCode.E92011);
        }
        List<InqSaleInquiryProductSpu> dbProducts = inqPurInquiryProductSpuService.listByIds(inquiryProductIds);
        if (CollUtil.isEmpty(dbProducts) || dbProducts.size() != inquiryProductIds.size()) {
            throw new ServiceException(InqErrorCode.E92011);
        }
        boolean allMatch = dbProducts.stream()
                .allMatch(p -> Objects.equals(p.getPurInquiryId(), inquiryId));
        if (!allMatch) {
            throw new ServiceException(InqErrorCode.E92011);
        }
        // 批量权限校验
        // 对象与逐报价权限已在 permissionQueryService 按锁后快照全批验证。
        // 报价数据合法性校验
        batchValidateQuotationData(saveVo);
    }

    /**
     * 批量校验报价数据合法性。
     * <p>
     * 新增报价ID必须为空；更新/删除报价ID必须非空且存在于库。
     *
     * @param saveVo 保存入参
     */
    private void batchValidateQuotationData(InqPurInquiryAppSaveVo saveVo) {
        Set<Long> allUpdateIds = new HashSet<>();
        Set<Long> allDeleteIds = new HashSet<>();
        for (InqPurInquiryAppProductSaveVo product : saveVo.getProductReqVoList()) {
            if (CollUtil.isNotEmpty(product.getUpdateQuotationList())) {
                product.getUpdateQuotationList().forEach(q -> {
                    if (Objects.isNull(q.getId())) {
                        throw new ServiceException(InqErrorCode.E92084);
                    }
                    allUpdateIds.add(q.getId());
                });
            }
            if (CollUtil.isNotEmpty(product.getDeleteQuotationIdList())) {
                allDeleteIds.addAll(product.getDeleteQuotationIdList());
            }
            if (CollUtil.isNotEmpty(product.getAddQuotationList())) {
                boolean hasId = product.getAddQuotationList().stream()
                        .anyMatch(q -> Objects.nonNull(q.getId()));
                if (hasId) {
                    throw new ServiceException(InqErrorCode.E92085);
                }
            }
            // 推荐产品报价校验
            if (CollUtil.isNotEmpty(product.getUpdateRecommendList())) {
                for (InqPurInquiryAppProductSpuRecommendSaveVo rec
                        : product.getUpdateRecommendList()) {
                    if (CollUtil.isNotEmpty(rec.getUpdateQuotationList())) {
                        rec.getUpdateQuotationList().forEach(q -> {
                            if (Objects.isNull(q.getId())) {
                                throw new ServiceException(InqErrorCode.E92086);
                            }
                            allUpdateIds.add(q.getId());
                        });
                    }
                    if (CollUtil.isNotEmpty(rec.getDeleteQuotationIdList())) {
                        allDeleteIds.addAll(rec.getDeleteQuotationIdList());
                    }
                    if (CollUtil.isNotEmpty(rec.getAddQuotationList())) {
                        boolean hasId = rec.getAddQuotationList().stream()
                                .anyMatch(q -> Objects.nonNull(q.getId()));
                        if (hasId) {
                            throw new ServiceException(InqErrorCode.E92087);
                        }
                    }
                }
            }
            if (CollUtil.isNotEmpty(product.getAddRecommendList())) {
                for (InqPurInquiryAppProductSpuRecommendSaveVo rec
                        : product.getAddRecommendList()) {
                    if (CollUtil.isNotEmpty(rec.getAddQuotationList())) {
                        boolean hasId = rec.getAddQuotationList().stream()
                                .anyMatch(q -> Objects.nonNull(q.getId()));
                        if (hasId) {
                            throw new ServiceException(InqErrorCode.E92087);
                        }
                    }
                }
            }
        }
        Set<Long> allCheckIds = new HashSet<>();
        allCheckIds.addAll(allUpdateIds);
        allCheckIds.addAll(allDeleteIds);
        if (CollUtil.isNotEmpty(allCheckIds)) {
            List<InqPurInquiryProductQuotation> dbQuotations =
                    inqPurInquiryProductQuotationService.listByIds(allCheckIds);
            if (dbQuotations.size() != allCheckIds.size()) {
                throw new ServiceException(InqErrorCode.E92088);
            }
        }
    }

    // ==================== 1. 主入口 ====================

    /**
     * 收集整单所有报价操作数据（新增/更新/删除），同时收集阶梯价和包装信息。
     * <p>
     * 通过 {@link QuotationCollector} 上下文类封装收集容器，避免方法参数过多。
     *
     * @param saveVo    保存入参
     * @param inquiryId 采购询价单ID
     * @param user      当前用户
     * @param collector 报价操作收集器上下文
     */
    private void collectQuotationOps(InqPurInquiryAppSaveVo saveVo, Long inquiryId,
                                     SecurityUserInfo user, QuotationCollector collector) {
        if (CollUtil.isEmpty(saveVo.getProductReqVoList())) {
            return;
        }
        for (InqPurInquiryAppProductSaveVo product : saveVo.getProductReqVoList()) {
            Long pdInfoId = product.getInquiryProductId();
            collector.getAffectedProductIds().add(pdInfoId);
            // 收集该询价产品的报价操作
            ProductQuotationContext ctx = new ProductQuotationContext(
                    inquiryId, pdInfoId, 0, user, collector);
            collectProductQuotationOps(ctx, product.getAddQuotationList(),
                    product.getUpdateQuotationList(), product.getDeleteQuotationIdList());
            // 收集推荐产品及其报价操作
            if (CollUtil.isNotEmpty(product.getUpdateRecommendList())) {
                for (InqPurInquiryAppProductSpuRecommendSaveVo rec
                        : product.getUpdateRecommendList()) {
                    ProductQuotationContext recCtx = new ProductQuotationContext(
                            inquiryId, rec.getId(), 1, user, collector);
                    collectProductQuotationOps(recCtx, rec.getAddQuotationList(),
                            rec.getUpdateQuotationList(), rec.getDeleteQuotationIdList());
                }
            }
            if (CollUtil.isNotEmpty(product.getAddRecommendList())) {
                for (InqPurInquiryAppProductSpuRecommendSaveVo rec
                        : product.getAddRecommendList()) {
                    rec.setId(IdWorker.getId());
                    rec.setInquiryId(inquiryId);
                    rec.setInquiryProductId(pdInfoId);
                    rec.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
                    rec.setOrgId(user.getOrgId());
                    rec.setTenantId(user.getTenantId());
                    ProductQuotationContext recCtx = new ProductQuotationContext(
                            inquiryId, rec.getId(), 1, user, collector);
                    collectProductQuotationOps(recCtx, rec.getAddQuotationList(),
                            rec.getUpdateQuotationList(), rec.getDeleteQuotationIdList());
                }
            }
        }
    }

    // ==================== 2. 前置批量校验 ====================

    /**
     * 从单个产品维度收集报价操作。
     * <p>
     * 将前端传来的 add/update/delete 报价列表转换为数据库实体，
     * 并同步收集每份报价对应的阶梯价和包装信息。
     * 通过 {@link ProductQuotationContext} 封装产品维度的公共参数。
     *
     * @param ctx        产品报价操作上下文
     * @param addList    前端新增报价列表
     * @param updateList 前端更新报价列表
     * @param deleteList 前端删除报价ID列表
     */
    private void collectProductQuotationOps(ProductQuotationContext ctx,
                                            List<InqPurInquiryAppProductQuotationSaveVo> addList,
                                            List<InqPurInquiryAppProductQuotationSaveVo> updateList,
                                            List<Long> deleteList) {
        // 处理新增报价
        if (CollUtil.isNotEmpty(addList)) {
            for (InqPurInquiryAppProductQuotationSaveVo vo : addList) {
                Long quotationId = IdWorker.getId();
                vo.setId(quotationId);
                vo.setInquiryId(ctx.getInquiryId());
                vo.setPdInfoId(ctx.getPdInfoId());
                vo.setSpuPdType(ctx.getSpuPdType());
                vo.setPurchaseQuoterId(ctx.getUser().getOriginalUser().getUserId());
                vo.setPurchaseQuoterName(ctx.getUser().getOriginalUser().getRealName());
                vo.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
                vo.setOrgId(ctx.getUser().getOrgId());
                vo.setTenantId(ctx.getUser().getTenantId());
                ctx.getCollector().getAddQuotations().add(BeanUtil.copyProperties(vo, InqPurInquiryProductQuotation.class));
                // 阶梯价/包装写产品档案（报价行须已关联sku，有值才提交）
                if (vo.getLadderList() != null) {
                    ctx.getCollector().getQuotationLadderMap().put(quotationId, vo);
                }
                if (vo.getPackageList() != null) {
                    ctx.getCollector().getQuotationPackageMap().put(quotationId, vo);
                }
            }
        }
        // 处理更新报价
        if (CollUtil.isNotEmpty(updateList)) {
            for (InqPurInquiryAppProductQuotationSaveVo vo : updateList) {
                vo.setInquiryId(ctx.getInquiryId());
                vo.setPdInfoId(ctx.getPdInfoId());
                vo.setSpuPdType(ctx.getSpuPdType());
                ctx.getCollector().getUpdateQuotations().add(BeanUtil.copyProperties(vo, InqPurInquiryProductQuotation.class));
                if (vo.getLadderList() != null) {
                    ctx.getCollector().getQuotationLadderMap().put(vo.getId(), vo);
                }
                if (vo.getPackageList() != null) {
                    ctx.getCollector().getQuotationPackageMap().put(vo.getId(), vo);
                }
            }
        }
        // 收集删除报价ID
        if (CollUtil.isNotEmpty(deleteList)) {
            ctx.getCollector().getDeleteQuotationIds().addAll(deleteList);
        }
    }

    // ==================== 3. 收集报价操作数据 ====================

    /**
     * 批量处理报价：新增、更新、删除，同步处理级联数据。
     * <p>
     * 【执行顺序】先删除（避免主键冲突）-> 再更新 -> 最后新增。
     * 使用本次保存收集器中的列表批量处理报价。
     *
     * @param processor 报价处理器上下文
     * @param personal 是否手动新增单，手动单不认领报价人
     */
    private void batchProcessQuotations(QuotationCollector collector, boolean personal) {
        // 合并删除的报价ID（前端删除 + supplierId变化清理）
        Set<Long> allDeleteIds = new HashSet<>();
        if (CollUtil.isNotEmpty(collector.getDeleteQuotationIds())) {
            allDeleteIds.addAll(collector.getDeleteQuotationIds());
        }
        allDeleteIds.addAll(collector.getChangedSupplierQuotationIds());
        // 批量删除报价及级联数据
        if (CollUtil.isNotEmpty(allDeleteIds)) {
            inqPurInquirySheetService.deleteQuotationRelatedDataByQuotationIds(allDeleteIds);
            inqPurInquiryProductQuotationService.removeByIds(allDeleteIds);
        }
        // 报价人认领：报价人为空的更新报价行自动置为当前操作人（批量更新前）
        if (!personal) {
            claimQuoterIfEmpty(collector.getUpdateQuotations());
        }
        // 批量更新报价字段（CASE-WHEN）
        if (CollUtil.isNotEmpty(collector.getUpdateQuotations())) {
            inqPurInquiryProductQuotationService.getBaseMapper()
                    .updateInfoColumnsBatch(collector.getUpdateQuotations());
        }
        // 批量新增报价
        if (CollUtil.isNotEmpty(collector.getAddQuotations())) {
            inqPurInquiryProductQuotationService.saveBatch(collector.getAddQuotations());
        }
        // 阶梯价/包装按报价行sku覆盖写产品档案（ID保留式合并+差异日志）
        if (personal) {
            List<InqPurInquiryProductQuotation> quotations = new ArrayList<>(collector.getAddQuotations());
            quotations.addAll(collector.getUpdateQuotations());
            personalService.saveQuotationArchives(quotations);
        } else {
            processArchiveLadderPackage(collector);
        }
    }

    /**
     * 报价人认领：报价行为空（purchaseQuoterId为空）的更新报价行自动置为当前操作人。
     */
    private void claimQuoterIfEmpty(List<InqPurInquiryProductQuotation> updateQuotations) {
        if (CollUtil.isEmpty(updateQuotations)) {
            return;
        }
        List<InqPurInquiryProductQuotation> needCheck = updateQuotations.stream()
                .filter(q -> Objects.isNull(q.getPurchaseQuoterId()))
                .toList();
        if (CollUtil.isEmpty(needCheck)) {
            return;
        }
        List<Long> ids = needCheck.stream().map(InqPurInquiryProductQuotation::getId).toList();
        Map<Long, InqPurInquiryProductQuotation> dbMap = inqPurInquiryProductQuotationService.listByIds(ids)
                .stream().collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, q -> q, (a, b) -> a));
        SecurityUserInfo user = SecurityUtil.getUser();
        for (InqPurInquiryProductQuotation vo : needCheck) {
            InqPurInquiryProductQuotation db = dbMap.get(vo.getId());
            if (Objects.isNull(db) || Objects.isNull(db.getPurchaseQuoterId())) {
                vo.setPurchaseQuoterId(user.getOriginalUser().getUserId());
                vo.setPurchaseQuoterName(user.getOriginalUser().getRealName());
            }
        }
    }

    /**
     * 阶梯价/包装写产品档案：对有提交阶梯价/包装列表（含空列表=清空）且已关联sku的报价行执行覆盖写。
     */
    private void processArchiveLadderPackage(QuotationCollector collector) {
        Map<Long, List<InqPurInquiryAppProductQuotationSaveVo>> skuPdIdMap = collector.getQuotationLadderMap().values().stream()
                .filter(pack -> Objects.nonNull(pack.getSkuPdId()))
                .collect(Collectors.groupingBy(InqPurInquiryAppProductQuotationSaveVo::getSkuPdId));
        if (CollUtil.isNotEmpty(collector.getQuotationLadderMap())) {
            for (Map.Entry<Long, List<InqPurInquiryAppProductQuotationSaveVo>> entry : skuPdIdMap.entrySet()) {
                if (Objects.isNull(entry.getKey())) {
                    continue;
                }
                InqPurInquiryAppProductQuotationSaveVo inqPurInquiryAppProductQuotationSaveVo = entry.getValue().get(0);
                inqPurInquiryQuotationLadderPriceService.mergeLadderToPdArchive(
                        BeanUtil.copyProperties(inqPurInquiryAppProductQuotationSaveVo, InqPurInquiryProductQuotation.class),
                        inqPurInquiryAppProductQuotationSaveVo.getLadderList());
            }
        }
        // 包装请求独立分组，不能依赖是否同时提交阶梯价。
        Map<Long, List<InqPurInquiryAppProductQuotationSaveVo>> packageSkuMap = collector.getQuotationPackageMap().values().stream()
                .filter(pack -> Objects.nonNull(pack.getSkuPdId()))
                .collect(Collectors.groupingBy(InqPurInquiryAppProductQuotationSaveVo::getSkuPdId));
        if (CollUtil.isNotEmpty(collector.getQuotationPackageMap())) {
            for (Map.Entry<Long, List<InqPurInquiryAppProductQuotationSaveVo>> entry : packageSkuMap.entrySet()) {
                if (Objects.isNull(entry.getKey())) {
                    continue;
                }
                InqPurInquiryAppProductQuotationSaveVo inqPurInquiryAppProductQuotationSaveVo = entry.getValue().get(0);
                inqPurInquiryQuotationPackageService.mergePackageToPdArchive(
                        BeanUtil.copyProperties(inqPurInquiryAppProductQuotationSaveVo, InqPurInquiryProductQuotation.class),
                        inqPurInquiryAppProductQuotationSaveVo.getPackageList());
            }
        }
    }

    /**
     * 处理报价supplierId变化：批量查询现有supplierId，识别变化项，删除级联数据。
     * <p>
     * 【需求5】原supplierId不为空且本次修改了supplierId时，删除原阶梯价/包装/附件。
     *
     * @param updateQuotations 更新报价列表
     * @return supplierId变化的报价ID集合
     */
    private Set<Long> handleSupplierIdChange(List<InqPurInquiryProductQuotation> updateQuotations) {
        if (CollUtil.isEmpty(updateQuotations)) {
            return new HashSet<>();
        }
        // 提取有supplierId的更新报价
        List<InqPurInquiryProductQuotation> hasSupplierUpdates = updateQuotations.stream()
                .filter(q -> Objects.nonNull(q.getId()))
                .toList();
        if (CollUtil.isEmpty(hasSupplierUpdates)) {
            return new HashSet<>();
        }
        // 批量查询现有报价的supplierId
        List<Long> updateIds = hasSupplierUpdates.stream()
                .map(InqPurInquiryProductQuotation::getId).toList();
        List<InqPurInquiryProductQuotation> dbQuotations =
                inqPurInquiryProductQuotationService.listByIds(updateIds);
        Map<Long, Long> dbHasSupplierMap = dbQuotations.stream()
                .filter(q -> Objects.nonNull(q.getSupplierId()))
                .collect(Collectors.toMap(
                        InqPurInquiryProductQuotation::getId,
                        InqPurInquiryProductQuotation::getSupplierId,
                        (o, n) -> o));
        // 识别supplierId发生变化的报价（原supplierId不为空且变化了）
        Set<Long> changedIds = new HashSet<>();
        for (InqPurInquiryProductQuotation vo : hasSupplierUpdates) {
            Long dbSupplierId = dbHasSupplierMap.get(vo.getId());
            if (Objects.nonNull(dbSupplierId)
                    && !Objects.equals(dbSupplierId, vo.getSupplierId())) {
                changedIds.add(vo.getId());
            }
        }
        // 删除这些报价的级联数据（阶梯价、包装、附件）
        if (CollUtil.isNotEmpty(changedIds)) {
            inqPurInquirySheetService.deleteQuotationRelatedDataByQuotationIds(changedIds);
        }
        return changedIds;
    }

    // ==================== 4. 批量处理报价 ====================

    /**
     * 批量更新询价产品字段（仅更新前端传过来的字段）。
     * <p>
     * 【需求1】pdId不为空的产品不允许修改产品信息，直接跳过。
     * 【消息收集】被修改的询价产品名称收集到报价操作收集器，
     * 用于文件处理后统一推送 PRODUCT_CHAT_MESSAGE 消息。
     *
     * @param productList  前端传来的询价产品列表
     * @param collector 报价和消息操作收集器
     */
    private void batchUpdateInquiryProducts(
            List<InqPurInquiryAppProductSaveVo> productList,
            QuotationCollector collector, Set<String> editableProducts, boolean personal) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        // 批量查询产品的pdId，过滤掉已建档的产品
        List<Long> productIds = productList.stream()
                .map(InqPurInquiryAppProductSaveVo::getInquiryProductId)
                .toList();
        List<InqSaleInquiryProductSpu> dbProducts = inqPurInquiryProductSpuService.listByIds(productIds);
        Set<Long> hasPdIdProductIds = dbProducts.stream()
                .filter(p -> Objects.nonNull(p.getPdId()))
                .map(InqSaleInquiryProductSpu::getInquiryProductId)
                .collect(Collectors.toSet());
        List<InqSaleInquiryProductSpu> updateList = new ArrayList<>();
        Set<Long> updatedProductIds = new HashSet<>();
        for (InqPurInquiryAppProductSaveVo vo : productList) {
            if (hasPdIdProductIds.contains(vo.getInquiryProductId())
                    || !editableProducts.contains(permissionQueryService.key(PdSpuSkuEnum.SPU.getType(), vo.getInquiryProductId()))) {
                continue;
            }
            InqSaleInquiryProductSpu update = BeanUtil.copyProperties(vo, InqSaleInquiryProductSpu.class);
            if (personal) {
                // 手动单已建档卡仅由前置换产品流程处理，此处只修改未建档卡展示资料。
                update = personalProductFields(vo);
            }
            updateList.add(update);
            updatedProductIds.add(vo.getInquiryProductId());
        }
        // 收集被修改的产品名称（PRODUCT类型消息）
        for (InqSaleInquiryProductSpu dbProduct : dbProducts) {
            if (updatedProductIds.contains(dbProduct.getInquiryProductId())) {
                String productName = dbProduct.getCodeName();
                if (CharSequenceUtil.isNotBlank(productName)) {
                    collector.getProductNames().add(productName);
                }
            }
        }
        if (CollUtil.isNotEmpty(updateList)) {
            inqPurInquiryProductSpuService.updateBatchById(updateList);
        }
    }

    private InqSaleInquiryProductSpu personalProductFields(InqPurInquiryAppProductSaveVo request) {
        InqSaleInquiryProductSpu update = new InqSaleInquiryProductSpu();
        update.setInquiryProductId(request.getInquiryProductId());
        update.setPdCnName(request.getPdCnName());
        update.setPdCnModel(request.getPdCnModel());
        update.setSpecsCnName(request.getSpecsCnName());
        update.setMeterUnitName(request.getMeterUnitName());
        update.setMeterUnitEnName(request.getMeterUnitEnName());
        update.setMeterUnitSymbol(request.getMeterUnitSymbol());
        update.setSaleRemark(request.getSaleRemark());
        return update;
    }

    /**
     * 批量保存推荐产品（含存在性校验和pdId变化处理）。
     * <p>
     * 【需求2】原pdId不为空且本次修改了pdId：删除原报价及级联数据，新增本次数据。
     * 【需求3】批量校验推荐产品是否已被删除（库中不存在则抛异常）。
     * 【消息收集】pdId变化导致已报价报价被删除的推荐产品名称收集到报价操作收集器。
     *
     * @param saveVo       保存入参
     * @param inquiryId    采购询价单ID
     * @param user         当前用户
     * @param collector 报价和消息操作收集器
     */
    private void batchSaveRecommendProducts(InqPurInquiryAppSaveVo saveVo, Long inquiryId,
                                            SecurityUserInfo user,
                                            QuotationCollector collector, Set<String> editableProducts) {
        if (CollUtil.isEmpty(saveVo.getProductReqVoList())) {
            return;
        }
        List<InqPurInquiryProductSpuRecommend> addRecList = new ArrayList<>();
        List<InqPurInquiryProductSpuRecommend> updateRecList = new ArrayList<>();
        List<Long> deleteRecIds = new ArrayList<>();
        for (InqPurInquiryAppProductSaveVo product : saveVo.getProductReqVoList()) {
            if (CollUtil.isNotEmpty(product.getUpdateRecommendList())) {
                updateRecList.addAll(BeanUtil.copyToList(product.getUpdateRecommendList().stream()
                                .filter(rec -> editableProducts.contains(permissionQueryService.key(PdSpuSkuEnum.SKU.getType(), rec.getId())))
                                .toList(),
                        InqPurInquiryProductSpuRecommend.class));
            }
            if (CollUtil.isNotEmpty(product.getAddRecommendList())) {
                for (InqPurInquiryAppProductSpuRecommendSaveVo rec
                        : product.getAddRecommendList()) {
                    rec.setInquiryId(inquiryId);
                    rec.setInquiryProductId(product.getInquiryProductId());
                    rec.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
                    rec.setOrgId(user.getOrgId());
                    rec.setTenantId(user.getTenantId());
                    addRecList.add(BeanUtil.copyProperties(rec, InqPurInquiryProductSpuRecommend.class));
                }
            }
            if (CollUtil.isNotEmpty(product.getDeleteRecommendIdList())) {
                deleteRecIds.addAll(product.getDeleteRecommendIdList());
            }
        }
        // 【需求3】批量校验更新的推荐产品是否已被删除
        validateRecommendExists(updateRecList);
        // 【需求2】处理pdId变化的推荐产品，收集已报价推荐产品名（PRODUCT类型消息）
        handleRecommendPdIdChange(updateRecList, collector);
        // 批量删除推荐产品及级联数据
        if (CollUtil.isNotEmpty(deleteRecIds)) {
            deleteRecommendProductsCascade(deleteRecIds);
        }
        // 批量新增
        if (CollUtil.isNotEmpty(addRecList)) {
            inqPurInquiryProductSpuRecommendService.saveBatch(addRecList);
        }
        // 批量更新
        if (CollUtil.isNotEmpty(updateRecList)) {
            inqPurInquiryProductSpuRecommendService.updateBatchById(updateRecList);
        }
    }

    /**
     * 批量删除推荐产品及级联数据（报价、阶梯价、包装、附件）。
     *
     * @param deleteRecIds 被删除的推荐产品ID列表
     */
    private void deleteRecommendProductsCascade(List<Long> deleteRecIds) {
        List<InqPurInquiryProductQuotation> recQuotations =
                inqPurInquiryProductQuotationService.list(
                        new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                                .in(InqPurInquiryProductQuotation::getPdInfoId, deleteRecIds)
                                .eq(InqPurInquiryProductQuotation::getSpuPdType, PdSpuSkuEnum.SKU.getType()));
        if (CollUtil.isNotEmpty(recQuotations)) {
            List<Long> quotationIds = recQuotations.stream()
                    .map(InqPurInquiryProductQuotation::getId).toList();
            inqPurInquirySheetService.deleteQuotationRelatedDataByQuotationIds(quotationIds);
            inqPurInquiryProductQuotationService.removeByIds(quotationIds);
        }
        inqPurInquiryProductSpuRecommendService.removeByIds(deleteRecIds);
    }

    /**
     * 批量校验推荐产品是否已被删除。
     *
     * @param updateRecList 需要更新的推荐产品列表
     */
    private void validateRecommendExists(List<InqPurInquiryProductSpuRecommend> updateRecList) {
        if (CollUtil.isEmpty(updateRecList)) {
            return;
        }
        List<Long> recIds = updateRecList.stream()
                .map(InqPurInquiryProductSpuRecommend::getId).toList();
        List<InqPurInquiryProductSpuRecommend> dbRecs =
                inqPurInquiryProductSpuRecommendService.listByIds(recIds);
        if (dbRecs.size() != recIds.size()) {
            throw new ServiceException(InqErrorCode.E92013);
        }
    }

    /**
     * 处理推荐产品pdId变化：原pdId不为空且本次修改了，删除原报价级联数据。
     * <p>
     * 【需求2】原pdId不为空且本次修改了pdId时：
     * 1. 查询该推荐产品的所有报价
     * 2. 删除这些报价的阶梯价、包装、附件
     * 3. 删除这些报价记录本身
     * 【消息收集】已报价的推荐产品名称收集到报价操作收集器，
     * 用于文件处理后统一推送 PRODUCT_CHAT_MESSAGE 消息。
     *
     * @param updateRecList 更新的推荐产品列表
     * @param collector 报价和消息操作收集器
     */
    private void handleRecommendPdIdChange(List<InqPurInquiryProductSpuRecommend> updateRecList,
                                           QuotationCollector collector) {
        if (CollUtil.isEmpty(updateRecList)) {
            return;
        }
        // 批量查询现有推荐产品
        List<Long> recIds = updateRecList.stream()
                .map(InqPurInquiryProductSpuRecommend::getId).toList();
        List<InqPurInquiryProductSpuRecommend> dbRecs =
                inqPurInquiryProductSpuRecommendService.listByIds(recIds);
        Map<Long, InqPurInquiryProductSpuRecommend> dbRecMap = dbRecs.stream()
                .collect(Collectors.toMap(InqPurInquiryProductSpuRecommend::getId, r -> r));
        // 识别pdId发生变化的推荐产品
        Set<Long> changedPdIdRecIds = new HashSet<>();
        for (InqPurInquiryProductSpuRecommend rec : updateRecList) {
            InqPurInquiryProductSpuRecommend dbRec = dbRecMap.get(rec.getId());
            if (Objects.isNull(dbRec)) {
                continue;
            }
            if (Objects.nonNull(dbRec.getPdId()) && Objects.nonNull(rec.getPdId())
                    && !Objects.equals(dbRec.getPdId(), rec.getPdId())) {
                changedPdIdRecIds.add(rec.getId());
            }
        }
        if (CollUtil.isEmpty(changedPdIdRecIds)) {
            return;
        }
        // 批量查询这些推荐产品的所有报价（spuPdType=1表示推荐产品）
        List<InqPurInquiryProductQuotation> recQuotations =
                inqPurInquiryProductQuotationService.list(
                        new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                                .in(InqPurInquiryProductQuotation::getPdInfoId, changedPdIdRecIds)
                                .eq(InqPurInquiryProductQuotation::getSpuPdType, 1));
        if (CollUtil.isEmpty(recQuotations)) {
            return;
        }
        // 收集已报价的推荐产品名称（PRODUCT类型消息）
        List<InqPurInquiryProductQuotation> quotedQuotations = recQuotations.stream()
                .filter(q -> Objects.equals(q.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue()))
                .toList();
        if (CollUtil.isNotEmpty(quotedQuotations)) {
            Set<Long> quotedRecIdSet = quotedQuotations.stream()
                    .map(InqPurInquiryProductQuotation::getPdInfoId)
                    .collect(Collectors.toSet());
            List<InqPurInquiryProductSpuRecommend> quotedRecs =
                    inqPurInquiryProductSpuRecommendService.listByIds(quotedRecIdSet);
            for (InqPurInquiryProductSpuRecommend rec : quotedRecs) {
                if (CharSequenceUtil.isNotBlank(rec.getCodeName())) {
                    collector.getProductNames().add(rec.getCodeName());
                }
            }
        }
        // 批量删除这些报价及级联数据
        List<Long> quotationIds = recQuotations.stream()
                .map(InqPurInquiryProductQuotation::getId).toList();
        inqPurInquirySheetService.deleteQuotationRelatedDataByQuotationIds(quotationIds);
        inqPurInquiryProductQuotationService.removeByIds(quotationIds);
    }

    // ==================== 5. 批量更新询价产品字段 ====================

    /**
     * 批量更新询价产品的报价状态。
     * <p>
     * 对每个受影响的询价产品，查询其自身及关联推荐产品的所有报价信息，
     * 只要存在已报价状态的记录，询价产品状态就设为已报价；否则设为未报价。
     *
     * @param affectedProductIds 受影响的询价产品ID集合
     * @param inquiryId          采购询价单ID
     */
    private void batchUpdateProductQuoteStatus(Set<Long> affectedProductIds, Long inquiryId) {
        if (CollUtil.isEmpty(affectedProductIds)) {
            return;
        }
        List<InqSaleInquiryProductSpu> dbProducts = inqPurInquiryProductSpuService
                .listByIds(affectedProductIds);
        if (CollUtil.isEmpty(dbProducts)) {
            return;
        }
        // 查询这些询价产品的推荐产品
        List<InqPurInquiryProductSpuRecommend> recommends =
                inqPurInquiryProductSpuRecommendService.list(
                        new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                                .eq(InqPurInquiryProductSpuRecommend::getInquiryId, inquiryId)
                                .in(InqPurInquiryProductSpuRecommend::getInquiryProductId,
                                        affectedProductIds));
        Map<Long, List<Long>> productRecommendMap = new HashMap<>();
        Set<Long> allPdInfoIds = new HashSet<>(affectedProductIds);
        if (CollUtil.isNotEmpty(recommends)) {
            for (InqPurInquiryProductSpuRecommend rec : recommends) {
                productRecommendMap
                        .computeIfAbsent(rec.getInquiryProductId(), k -> new ArrayList<>())
                        .add(rec.getId());
                allPdInfoIds.add(rec.getId());
            }
        }
        // 批量查询所有相关报价中已报价的记录
        List<InqPurInquiryProductQuotation> allQuotations =
                inqPurInquiryProductQuotationService.list(
                        new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                                .eq(InqPurInquiryProductQuotation::getInquiryId, inquiryId)
                                .in(InqPurInquiryProductQuotation::getPdInfoId, allPdInfoIds)
                                .eq(InqPurInquiryProductQuotation::getIsQuoted,
                                        BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
        Set<Long> quotedPdInfoIds = allQuotations.stream()
                .map(InqPurInquiryProductQuotation::getPdInfoId)
                .collect(Collectors.toSet());
        // 判断每个询价产品的报价状态
        List<InqSaleInquiryProductSpu> needUpdateProducts = new ArrayList<>();
        for (InqSaleInquiryProductSpu product : dbProducts) {
            Long pdId = product.getInquiryProductId();
            boolean hasQuoted = quotedPdInfoIds.contains(pdId);
            if (!hasQuoted && productRecommendMap.containsKey(pdId)) {
                hasQuoted = productRecommendMap.get(pdId).stream()
                        .anyMatch(quotedPdInfoIds::contains);
            }
            Integer targetStatus = hasQuoted ? BizInquiryProductQuotationStatusEnum.QUOTED.getValue()
                    : BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue();
            if (!Objects.equals(product.getIsQuoted(), targetStatus)) {
                InqSaleInquiryProductSpu update = new InqSaleInquiryProductSpu();
                update.setInquiryProductId(pdId);
                update.setIsQuoted(targetStatus);
                needUpdateProducts.add(update);
            }
        }
        if (CollUtil.isNotEmpty(needUpdateProducts)) {
            inqPurInquiryProductSpuService.updateBatchById(needUpdateProducts);
        }
    }

    // ==================== 6. 批量保存推荐产品 ====================

    /**
     * 处理已报价的报价信息变更：保存历史记录，收集QUOTATION类型消息产品名。
     * <p>
     * 【需求6】销售指导价变化时插入报价历史记录。
     * 【消息收集】已报价的报价对应产品名称收集到报价操作收集器，
     * 用于文件处理后统一推送 QUOTATION_CHAT_MESSAGE 消息。
     *
     * @param updateQuotations 本次更新的报价列表
     * @param collector 报价和消息操作收集器
     */
    private void processQuotedQuotationChanges(List<InqPurInquiryProductQuotation> updateQuotations,
                                               QuotationCollector collector) {
        // 历史在最终态统一保存，此处只批量查询消息所需的产品名称。
        List<InqPurInquiryProductQuotation> quotes = inqPurInquiryProductQuotationService.listByIds(
                        updateQuotations.stream().map(InqPurInquiryProductQuotation::getId).toList()).stream()
                .filter(row -> Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())).toList();
        Set<Long> productIds = quotes.stream().filter(row -> Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType()))
                .map(InqPurInquiryProductQuotation::getPdInfoId).collect(Collectors.toSet());
        Set<Long> recIds = quotes.stream().filter(row -> Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SKU.getType()))
                .map(InqPurInquiryProductQuotation::getPdInfoId).collect(Collectors.toSet());
        if (!productIds.isEmpty()) {
            inqPurInquiryProductSpuService.listByIds(productIds).stream().map(InqSaleInquiryProductSpu::getCodeName)
                    .filter(CharSequenceUtil::isNotBlank).forEach(collector.getQuotationNames()::add);
        }
        if (!recIds.isEmpty()) {
            inqPurInquiryProductSpuRecommendService.listByIds(recIds).stream().map(InqPurInquiryProductSpuRecommend::getCodeName)
                    .filter(CharSequenceUtil::isNotBlank).forEach(collector.getQuotationNames()::add);
        }
    }

    /**
     * 统一推送两种类型的聊天消息。
     * <p>
     * 【消息类型区分】
     * - QUOTATION_CHAT_MESSAGE：报价修改相关的消息（销售指导价变化等）
     * - PRODUCT_CHAT_MESSAGE：产品修改相关的消息（询价产品字段更新、推荐产品pdId变化导致报价删除等）
     * <p>
     * 【调用时机】必须在文件处理完成后调用，确保文件保存和消息推送互不干扰。
     *
     * @param collector 报价和消息操作收集器
     * @param sheet        采购询价单
     * @param user         当前用户
     */
    private void pushAllMessages(QuotationCollector collector,
                                 InqPurInquirySheet sheet, SecurityUserInfo user) {
        // 推送 QUOTATION 类型消息（报价修改）
        for (String productName : collector.getQuotationNames()) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(
                    sheet, user.getOriginalUser(), productName,
                    InqChatGroupMessageService.QUOTATION_CHAT_MESSAGE);
        }
        // 推送 PRODUCT 类型消息（产品修改）
        for (String productName : collector.getProductNames()) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(
                    sheet, user.getOriginalUser(), productName,
                    InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE);
        }
    }

    // ==================== 7. 批量更新产品报价状态 ====================

    /**
     * 处理文件关联关系。
     * <p>
     *
     * @param productReqVoList 产品保存入参列表
     */
    private void processFileRelations(List<InqPurInquiryAppProductSaveVo> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<BizFileReq> files = new ArrayList<>();
        for (InqPurInquiryAppProductSaveVo product : products) {
            collectFiles(files, product.getFileReq(), product.getInquiryProductId(), FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
            collectQuotationFiles(files, product.getAddQuotationList());
            collectQuotationFiles(files, product.getUpdateQuotationList());
            List<InqPurInquiryAppProductSpuRecommendSaveVo> recommends = new ArrayList<>();
            if (product.getAddRecommendList() != null) {
                recommends.addAll(product.getAddRecommendList());
            }
            if (product.getUpdateRecommendList() != null) {
                recommends.addAll(product.getUpdateRecommendList());
            }
            for (InqPurInquiryAppProductSpuRecommendSaveVo rec : recommends) {
                collectFiles(files, rec.getFileReq(), rec.getId(), FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
                collectQuotationFiles(files, rec.getAddQuotationList());
                collectQuotationFiles(files, rec.getUpdateQuotationList());
            }
        }
        if (!files.isEmpty()) {
            sysFileService.updateFileRelated(files);
        }
    }

    private void collectQuotationFiles(List<BizFileReq> files, List<InqPurInquiryAppProductQuotationSaveVo> quotations) {
        if (quotations != null) {
            for (InqPurInquiryAppProductQuotationSaveVo quotation : quotations) {
                collectFiles(files, quotation.getFileReq(), quotation.getId(),
                        FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());
            }
        }
    }

    private void collectFiles(List<BizFileReq> files, List<BizFileReq> requests, Long objId, Integer objType) {
        if (requests != null) {
            for (BizFileReq request : requests) {
                request.setObjId(objId);
                request.setObjType(objType);
                files.add(request);
            }
        }
    }

    // ==================== 8. 已报价报价：历史记录 + 消息推送 ====================

    /**
     * 分页查询 APP 端可见的采购询价单，并补充参与人等页面信息。
     *
     * @param queryVO 分页和筛选条件
     * @return 采购询价单分页结果
     */
    public Page<InqPurInquirySheetPageRespVo> pageAppQuery(InqPurInquirySheetQueryVo queryVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        RecordTimeUtil.task("采购询价单App列表");
        RecordTimeUtil.start("设置数据权限");
        inqPurInquiryQueryService.setData(queryVO, user);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询列表");
        Page<InqPurInquirySheetPageRespVo> respVoPage = inqPurInquirySheetService.getBaseMapper()
                .pageQuery(queryVO, new Page<>(queryVO.getPageNum(), queryVO.getPageSize()));
        List<InqPurInquirySheetPageRespVo> records = respVoPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return respVoPage;
        }
        RecordTimeUtil.stop();
        List<Long> ids = records.stream().map(InqPurInquirySheetPageRespVo::getInquiryId).toList();
        RecordTimeUtil.start("采购询价单参与人");
        // 2026-01-07 采购询价单参与人
        Map<Long, List<InqInquiryPerson>> participantsMap = inqInquiryPersonService.purParticipantsMap(ids);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("填充");
        String creator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        records.forEach(e -> {
            e.setParticipantNames(CollUtil.join(participantsMap.getOrDefault(e.getInquiryId(),
                    new ArrayList<>()).stream().map(InqInquiryPerson::getUserName).toList(), ","));
            e.setCreateName(Objects.equals(e.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                    ? e.getPreparedName() : creator);
        });
        List<InqPurInquirySheetPageRespVo> existsCreateInquiryList = records.stream()
                .filter(r -> Objects.equals(InqPurInquirySourceEnum.MIGRATED.getValue(), r.getSource())).toList();
        sysUserCommonService.setUserName(existsCreateInquiryList, InqPurInquirySheetPageRespVo::getCreateBy,
                InqPurInquirySheetPageRespVo::setCreateName);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return respVoPage;
    }


    // ==================== 9. 文件处理 ====================


    // APP原保存上下文收拢在既有服务中，避免为单个调用再拆模型类。

    /**
     * APP询价保存内部阶段数据，禁止作为接口载荷。
     *
     * @author kimi0614
     * @since 2026-10-22
     */
    @Getter
    private static class QuotationCollector {
        /**
         * 新增报价收集器
         */
        private final List<InqPurInquiryProductQuotation> addQuotations = new ArrayList<>();
        /**
         * 更新报价收集器
         */
        private final List<InqPurInquiryProductQuotation> updateQuotations = new ArrayList<>();
        /**
         * 删除报价ID收集器
         */
        private final List<Long> deleteQuotationIds = new ArrayList<>();
        /**
         * 阶梯价收集器：报价id -> 带阶梯价列表的报价VO（ladderList非null才收集）
         */
        private final Map<Long, InqPurInquiryAppProductQuotationSaveVo> quotationLadderMap = new HashMap<>();
        /**
         * 包装信息收集器：报价id -> 带包装列表的报价VO（packageList非null才收集）
         */
        private final Map<Long, InqPurInquiryAppProductQuotationSaveVo> quotationPackageMap = new HashMap<>();
        /**
         * 受影响的询价产品ID收集器
         */
        private final Set<Long> affectedProductIds = new HashSet<>();

        /**
         * 更新供货商后需删除并重建的报价ID。
         */
        private final Set<Long> changedSupplierQuotationIds = new HashSet<>();

        /**
         * 有报价内容变化的产品名称。
         */
        private final Set<String> quotationNames = new HashSet<>();

        /**
         * 有产品内容变化的产品名称。
         */
        private final Set<String> productNames = new HashSet<>();
    }

    /**
     * APP询价保存内部阶段数据，禁止作为接口载荷。
     *
     * @author kimi0614
     * @since 2026-10-22
     */
    @Getter
    private static class ProductQuotationContext {
        /**
         * 采购询价单ID
         */
        private final Long inquiryId;
        /**
         * 产品/推荐产品ID
         */
        private final Long pdInfoId;
        /**
         * 0=询价产品, 1=推荐产品
         */
        private final int spuPdType;
        /**
         * 当前用户
         */
        private final SecurityUserInfo user;
        /**
         * 报价操作收集器
         */
        private final QuotationCollector collector;

        ProductQuotationContext(Long inquiryId, Long pdInfoId, int spuPdType,
                                SecurityUserInfo user, QuotationCollector collector) {
            this.inquiryId = inquiryId;
            this.pdInfoId = pdInfoId;
            this.spuPdType = spuPdType;
            this.user = user;
            this.collector = collector;
        }
    }
}
