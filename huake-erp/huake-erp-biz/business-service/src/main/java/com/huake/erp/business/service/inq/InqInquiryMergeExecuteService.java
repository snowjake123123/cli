package com.huake.erp.business.service.inq;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqMergeActionEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.service.inq.model.InqMergePlan;
import com.huake.erp.business.service.inq.model.InqMergeProductTarget;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergeExecuteRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 多单合并最外层事务，迁入、历史、审计和清源原子提交。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryMergeExecuteService {

    private final InqInquiryWriteGuardService guardService;
    private final InqInquiryWriteMapper writeMapper;
    private final InqInquiryMergeQueryService mergeQueryService;
    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquiryMergePlanService planService;
    private final InqInquirySnapshotService snapshotService;
    private final InqChatGroupMessageService chatMessageService;
    @Resource
    private InqInquiryDataMapper dataMapper;
    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private InqQuotationHistoryService historyService;
    @Resource
    private InqInquiryStatusService statusService;
    @Resource
    private SysFileService sysFileService;

    /**
     * 按统一锁序重读并依来源顺序重新计算后执行；失败时整批事务回滚。
     *
     * @param request 有序来源列表及唯一保留单
     * @return 精简合并结果
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InqPurInquiryMergeExecuteRespVo execute(InqPurInquiryMergeReqVo request) {
        validateMergeRequest(request);
        log.info("询价批量合并开始，sourceCount={}，target={}", request.getSourceInquiryIds().size(), request.getTargetInquiryId());
        // 1. 执行前复用批量前置校验，先返回单据不存在、方向、状态或权限的具体业务错误。
        mergeQueryService.checkMergeBatch(request);
        // 2. 一次锁定所有来源和保留单，并在锁内重建整批计划，防止校验后状态变化。
        List<Long> sourceIds = request.getSourceInquiryIds();
        List<Long> inquiryIds = new ArrayList<>(sourceIds);
        inquiryIds.add(request.getTargetInquiryId());
        InqInquiryWriteContext write = guardService.lock(inquiryIds);
        accessService.requireMergePermission(inquiryIds.stream().map(write.getPurchaseHeads()::get).toList());
        List<InqPurInquirySheet> sources = sourceIds.stream().map(write.getPurchaseHeads()::get).toList();
        InqPurInquirySheet target = write.getPurchaseHeads().get(request.getTargetInquiryId());
        List<Long> saleIds = JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                ? List.of(target.getSourceOrderId()) : List.of();
        InqInquirySnapshot snapshot = snapshotService.load(inquiryIds, saleIds);
        List<InqMergePlan> plans = planService.prepareBatch(sources, target, snapshot, true);
        InqInquirySnapshot cleanup = snapshotService.manualInquirySubset(snapshot, sourceIds);
        Map<String, Long> existingFiles = existingFileKeys(snapshot, cleanup);
        Set<String> mainObjects = existingMainObjects(snapshot, cleanup);
        materialize(plans);
        // 3. 汇总最终态并在循环外批量写入；附件映射仍按来源顺序计算。
        persistBatch(plans, existingFiles, mainObjects);
        // 4. 仅在所有迁入资料写入成功后统一清理来源单。
        snapshotService.removeManualInquiryData(sourceIds, cleanup);
        write.getDeletedInquiryIds().addAll(sourceIds);
        write.getChangedInquiryIds().add(target.getInquiryId());
        saveMergeRecords(sources, target);
        registerMergeLogs(sources, target);
        // 5. Controller 的 @SysLog 记录操作，群聊消息只在业务提交成功后发送。
        InqPurInquiryMergeExecuteRespVo response = new InqPurInquiryMergeExecuteRespVo();
        response.setTargetInquiryId(target.getInquiryId());
        response.setTargetSheetCode(target.getSheetCode());
        Set<Long> publishedChanges = plans.stream().flatMap(plan -> plan.getPublishedQuotationIds().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        notifyQuotationChanges(target, plans.get(plans.size() - 1), publishedChanges);
        log.info("询价批量合并成功，sourceCount={}，target={}", sources.size(), target.getInquiryId());
        return response;
    }

    /**
     * 计算本次合并会更新的已报价行数量，不写入任何业务数据。
     *
     * @param request 与执行接口相同的合并参数
     * @return 已报价且销售可见字段发生变化的报价行数量
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Integer preview(InqPurInquiryMergeReqVo request) {
        validateMergeRequest(request);
        mergeQueryService.checkMergeBatch(request);
        List<Long> sourceIds = request.getSourceInquiryIds();
        List<Long> inquiryIds = new ArrayList<>(sourceIds);
        inquiryIds.add(request.getTargetInquiryId());
        List<InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(inquiryIds);
        if (heads.size() != inquiryIds.size()) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        Map<Long, InqPurInquirySheet> headMap = heads.stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, item -> item));
        List<InqPurInquirySheet> sources = sourceIds.stream().map(headMap::get).toList();
        InqPurInquirySheet target = headMap.get(request.getTargetInquiryId());
        List<Long> saleIds = JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                ? List.of(target.getSourceOrderId()) : List.of();
        InqInquirySnapshot snapshot = snapshotService.load(inquiryIds, saleIds);
        List<InqMergePlan> plans = planService.prepareBatch(sources, target, snapshot, false);
        return planService.summarizeBatch(plans).getChangedPublishedQuotationCount();
    }

    private void validateMergeRequest(InqPurInquiryMergeReqVo request) {
        if (request == null || request.getSourceInquiryIds() == null || request.getSourceInquiryIds().isEmpty()
                || request.getSourceInquiryIds().size() > 100 || request.getTargetInquiryId() == null
                || request.getTargetInquiryId() <= 0 || request.getSourceInquiryIds().stream().anyMatch(id -> id == null || id <= 0)
                || request.getSourceInquiryIds().contains(request.getTargetInquiryId())
                || request.getSourceInquiryIds().stream().distinct().count() != request.getSourceInquiryIds().size()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    private void saveMergeRecords(List<InqPurInquirySheet> sources, InqPurInquirySheet target) {
        SimpleUserInfo operator = SecurityUtil.getOriginSimpleUser();
        Date now = new Date();
        List<BizOrderChangeRecord> records = sources.stream().map(source -> {
            BizOrderChangeRecord record = new BizOrderChangeRecord();
            record.setId(IdWorker.getId());
            record.setDataId(target.getInquiryId());
            record.setDataCode(target.getSheetCode());
            record.setSourceType(BizSourceBillTypeEnum.INQ_PUR_INQUIRY.getValue());
            record.setOperateEnum(BizOrderOperateTypeEnum.MERGE.getValue());
            record.setOperateType(BizOrderOperateTypeEnum.MERGE.getOperateType());
            record.setChangeDescription("采购询价单 " + source.getSheetCode() + " 已合并至 " + target.getSheetCode());
            record.setOperateBy(operator.getUserId());
            record.setOperateAccount(operator.getUserNo());
            record.setOperateName(operator.getRealName());
            record.setOperateTime(now);
            record.setOrgId(operator.getOrgId());
            record.setTenantId(operator.getTenantId());
            return record;
        }).toList();
        orderChangeRecordService.saveBatch(records);
    }

    private void registerMergeLogs(List<InqPurInquirySheet> sources, InqPurInquirySheet target) {
        SimpleUserInfo operator = SecurityUtil.getOriginSimpleUser();
        List<SysFieldChangeLog> logs = sources.stream().map(source -> {
            SysFieldChangeLog log = new SysFieldChangeLog();
            log.setEntityId(target.getInquiryId());
            log.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
            log.setActionType(FieldChangeActionType.UPDATE.getCode());
            log.setActionTitle("action.InqPurInquirySheet.merge");
            log.setActionTitleParams(source.getSheetCode() + "," + target.getSheetCode());
            return log;
        }).toList();
        if (logs.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fieldChangeLogService.recordIndependentOperationLogs(operator, logs);
            }
        });
    }

    /**
     * 将计划中的临时主键替换为持久化主键，并同步修正映射。
     *
     * @param plan 已确认合并计划
     */
    private void materialize(List<InqMergePlan> plans) {
        Map<Long, Long> products = new HashMap<>();
        Map<Long, Long> quotations = new HashMap<>();
        Map<Long, Date> productCreateTimes = new HashMap<>();
        // 负数是跨计划稳定占位键；同一新增对象只分配一次真实主键。
        for (InqMergePlan plan : plans) {
            plan.getProducts().keySet().stream().filter(id -> id < 0).forEach(id -> {
                // 预生成ID供跨来源计划中的产品、报价和附件建立同一目标关联。
                products.computeIfAbsent(id, ignored -> IdWorker.getId());
                productCreateTimes.computeIfAbsent(id, ignored -> new Date());
            });
            plan.getQuotations().keySet().stream().filter(id -> id < 0).forEach(id -> {
                // 预生成报价ID供报价附件和来源报价映射关联同一迁入行。
                quotations.computeIfAbsent(id, ignored -> IdWorker.getId());
            });
        }
        for (InqMergePlan plan : plans) {
            remapProducts(plan, products, productCreateTimes);
            remapQuotations(plan, products, quotations);
        }
    }

    private void remapProducts(InqMergePlan plan, Map<Long, Long> ids, Map<Long, Date> createTimes) {
        Map<Long, InqSaleInquiryProductSpu> remapped = new LinkedHashMap<>();
        plan.getProducts().forEach((oldId, product) -> {
            Long id = ids.getOrDefault(oldId, oldId);
            if (oldId < 0) {
                product.setInquiryProductId(id);
                product.setCreateTime(createTimes.get(oldId));
            }
            remapped.put(id, product);
        });
        plan.getProducts().clear();
        plan.getProducts().putAll(remapped);
        plan.getProductMappings().replaceAll((sourceId, target) -> target == null ? null
                : new InqMergeProductTarget(ids.getOrDefault(target.id(), target.id()), target.type(),
                target.pdId(), target.invalid()));
    }

    private void remapQuotations(InqMergePlan plan, Map<Long, Long> products, Map<Long, Long> quotations) {
        Map<Long, InqPurInquiryProductQuotation> remapped = new LinkedHashMap<>();
        plan.getQuotations().forEach((oldId, quotation) -> {
            Long id = quotations.getOrDefault(oldId, oldId);
            if (oldId < 0) {
                quotation.setId(id);
                quotation.setPdInfoId(products.getOrDefault(quotation.getPdInfoId(), quotation.getPdInfoId()));
            }
            remapped.put(id, quotation);
        });
        plan.getQuotations().clear();
        plan.getQuotations().putAll(remapped);
        plan.getQuotationMappings().replaceAll((sourceId, targetId) -> quotations.getOrDefault(targetId, targetId));
    }

    /**
     * 把按来源顺序叠加的计划压成一组最终态并批量持久化。
     *
     * @param plans         来源顺序计划
     * @param existingFiles 保留单已关联和本次已排入迁移的文件键
     * @param mainObjects   已有主图对象键
     */
    private void persistBatch(List<InqMergePlan> plans, Map<String, Long> existingFiles, Set<String> mainObjects) {
        InqMergePlan finalPlan = plans.get(plans.size() - 1);
        Set<Long> newProducts = new LinkedHashSet<>();
        Set<Long> newQuotations = new LinkedHashSet<>();
        Set<Long> changedQuotations = new LinkedHashSet<>();
        Set<Long> publishedChanges = new LinkedHashSet<>();
        for (InqMergePlan plan : plans) {
            plan.getProductMappings().entrySet().stream()
                    .filter(row -> plan.getProductActions().get(row.getKey()) == InqMergeActionEnum.ADD)
                    .map(Map.Entry::getValue).filter(Objects::nonNull).map(InqMergeProductTarget::id)
                    .forEach(newProducts::add);
            plan.getQuotationMappings().forEach((sourceId, targetId) -> {
                InqMergeActionEnum action = plan.getQuotationActions().get(sourceId);
                if (action == InqMergeActionEnum.ADD) {
                    newQuotations.add(targetId);
                } else if (action == InqMergeActionEnum.OVERWRITE) {
                    changedQuotations.add(targetId);
                }
            });
            changedQuotations.addAll(plan.getChangedQuotationIds());
            publishedChanges.addAll(plan.getPublishedQuotationIds());
        }
        changedQuotations.removeAll(newQuotations);
        if (!newProducts.isEmpty()) {
            dataMapper.insertProducts(newProducts.stream().map(finalPlan.getProducts()::get).toList());
        }
        if (!newQuotations.isEmpty()) {
            dataMapper.insertQuotations(newQuotations.stream().map(finalPlan.getQuotations()::get).toList());
        }
        List<InqPurInquiryProductQuotation> changed = changedQuotations.stream()
                .map(finalPlan.getQuotations()::get).toList();
        if (!changed.isEmpty()) {
            dataMapper.updateQuotations(changed);
        }
        persistFiles(plans, existingFiles, mainObjects);
        if (!publishedChanges.isEmpty()) {
            historyService.savePublishedChanges(publishedChanges.stream().map(finalPlan.getQuotations()::get).toList());
        }
        statusService.recalculate(finalPlan.getTarget(), finalPlan.getProducts().values(),
                finalPlan.getRecommendations().values(), finalPlan.getQuotations().values());
    }

    /**
     * 把源单附件重新关联到目标产品或报价，使用现有公共文件关联服务。
     *
     * @param plans       来源顺序计划
     * @param existing    跨来源共享的文件关联去重键
     * @param mainObjects 已有及本次已分配主图的对象键
     */
    private void persistFiles(List<InqMergePlan> plans, Map<String, Long> existing, Set<String> mainObjects) {
        Map<String, BizFileReq> requests = new LinkedHashMap<>();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        for (InqMergePlan plan : plans) {
            InqInquirySnapshot source = snapshotService.manualInquirySubset(plan.getData(), plan.getSource().getInquiryId());
            Map<Long, InqMergeProductTarget> products = plan.getProductMappings().entrySet().stream()
                    .filter(row -> plan.getProductActions().get(row.getKey()) != InqMergeActionEnum.SKIP_EMPTY)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            for (SysFileRelated file : source.getFiles().values()) {
                Long targetId = fileTarget(plan, file, products, plan.getQuotationMappings());
                if (targetId == null || existing.containsKey(fileKey(file.getObjType(), targetId, file.getFileId()))) {
                    continue;
                }
                SysFileRelated row = JSON.parseObject(JSON.toJSONString(file), SysFileRelated.class);
                row.setRelatedId(null);
                row.setObjId(targetId);
                row.setObjType(file.getObjType());
                row.setCreateBy(simpleUser.getUserId());
                row.setCreateTime(new Date());
                row.setIsMain(Objects.equals(file.getIsMain(), FileMainImgEnum.IS_FILE_MAIN.getValue())
                        && mainObjects.add(file.getObjType() + ":" + targetId)
                        ? FileMainImgEnum.IS_FILE_MAIN.getValue() : FileMainImgEnum.NOT_FILE_MAIN.getValue());
                String objectKey = file.getObjType() + ":" + targetId;
                BizFileReq request = requests.computeIfAbsent(objectKey, ignored -> new BizFileReq()
                        .withObjType(file.getObjType()).withObjId(targetId));
                request.getAddFileList().add(row);
                existing.put(fileKey(file.getObjType(), targetId, file.getFileId()), -1L);
            }
        }
        if (!requests.isEmpty()) {
            sysFileService.updateFileRelated(new ArrayList<>(requests.values()));
        }
    }

    /**
     * 解析源附件对应的目标业务对象。
     *
     * @param plan       单个来源的确定性迁入计划
     * @param file       源附件关联
     * @param products   源产品到目标产品的映射
     * @param quotations 源报价到目标报价的映射
     * @return 目标对象主键；无对应目标时返回空
     */
    private Long fileTarget(InqMergePlan plan, SysFileRelated file,
                            Map<Long, InqMergeProductTarget> products, Map<Long, Long> quotations) {
        if (Objects.equals(file.getObjType(), FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())) {
            return quotations.get(file.getObjId());
        }
        if (Objects.equals(file.getObjType(), FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType())
                && Objects.equals(file.getObjId(), plan.getSource().getInquiryId())) {
            return Objects.equals(plan.getTarget().getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                    ? plan.getTarget().getSourceOrderId() : plan.getTarget().getInquiryId();
        }
        InqMergeProductTarget product = products.get(file.getObjId());
        return product == null ? null : product.id();
    }

    /**
     * 生成对象类型、对象主键和文件主键组成的关联去重键。
     *
     * @param type     文件对象类型
     * @param objectId 业务对象主键
     * @param fileId   文件主键
     * @return 稳定关联键
     */
    private String fileKey(Integer type, Long objectId, Long fileId) {
        return type + ":" + objectId + ":" + fileId;
    }

    private Map<String, Long> existingFileKeys(InqInquirySnapshot snapshot, InqInquirySnapshot cleanup) {
        return snapshot.getFiles().values().stream().filter(row -> !cleanup.getFiles().containsKey(row.getRelatedId()))
                .collect(Collectors.toMap(row -> fileKey(row.getObjType(), row.getObjId(), row.getFileId()),
                        SysFileRelated::getRelatedId, (first, second) -> first));
    }

    private Set<String> existingMainObjects(InqInquirySnapshot snapshot, InqInquirySnapshot cleanup) {
        return snapshot.getFiles().values().stream().filter(row -> !cleanup.getFiles().containsKey(row.getRelatedId())
                        && Objects.equals(row.getIsMain(), FileMainImgEnum.IS_FILE_MAIN.getValue()))
                .map(row -> row.getObjType() + ":" + row.getObjId()).collect(Collectors.toCollection(HashSet::new));
    }

    private void notifyQuotationChanges(InqPurInquirySheet target, InqMergePlan plan, Set<Long> publishedChanges) {
        List<String> productNames = new ArrayList<>();
        publishedChanges.stream().sorted().forEach(id -> {
            var quote = plan.getQuotations().get(id);
            String name = Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                    ? plan.getProducts().get(quote.getPdInfoId()).getPdCnName()
                    : plan.getRecommendations().get(quote.getPdInfoId()).getPdCnName();
            if (name != null && !productNames.contains(name)) {
                productNames.add(name);
            }
        });
        if (!productNames.isEmpty()) {
            SecurityUserInfo actor = SecurityUtil.getUser().getOriginalUser();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    productNames.forEach(name -> chatMessageService.sendSaleInquiryChatMessage(target, actor, name,
                            InqChatGroupMessageService.QUOTATION_CHAT_MESSAGE));
                }
            });
        }
    }

}
