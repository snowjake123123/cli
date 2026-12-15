package com.huake.erp.business.service.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.inq.InqInquiryCandidateMapper;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergedRecommendConvertReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergedRecommendPageReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergedRecommendCandidateRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 本单合并普通卡转换为推荐，原报价、历史和下游关系均保持主键。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryConversionService {

    private final InqInquiryCandidateMapper candidateMapper;
    private final InqInquiryWriteMapper writeMapper;
    private final InqInquiryDataMapper dataMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquirySnapshotService snapshotService;
    private final InqInquiryWriteGuardService guardService;
    private final InqInquiryStatusService statusService;
    private final InqChatGroupMessageService chatMessageService;
    private final SysFileService sysFileService;

    /**
     * 数据库分页筛选并校验当前可转换产品。
     *
     * @param query 单据、母卡和分页
     * @return 不含价格明细的候选分页
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<InqPurInquiryMergedRecommendCandidateRespVo> candidates(InqPurInquiryMergedRecommendPageReqVo query) {
        // 1. 校验真实单据与母卡归属。
        List<InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(List.of(query.getInquiryId()));
        if (heads.size() != 1) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        InqPurInquirySheet head = heads.get(0);
        requireHead(head);
        InqInquirySnapshot data = snapshotService.load(List.of(head.getInquiryId()), List.of(head.getSourceOrderId()));
        InqSaleInquiryProductSpu parent = data.getProducts().get(query.getParentProductId());
        if (parent == null || !Objects.equals(parent.getPurInquiryId(), head.getInquiryId())
                || Objects.equals(parent.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            throw new ServiceException(InqErrorCode.E92095);
        }
        if (query.getPageNum() == null || query.getPageNum() < 1 || query.getPageSize() == null
                || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        // 2. 分页和总数均由数据库完成，候选校验复用已加载快照。
        Page<InqPurInquiryMergedRecommendCandidateRespVo> result = candidateMapper.recommendCandidates(
                new Page<>(query.getPageNum(), query.getPageSize()), query);
        for (InqPurInquiryMergedRecommendCandidateRespVo row : result.getRecords()) {
            requireCandidate(data, row.getProductId(), query.getParentProductId());
        }
        return result;
    }

    /**
     * 将合并普通卡迁入前端已创建的空推荐子卡，保留原报价及产品文件。
     *
     * @param request 单选转换
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void convert(InqPurInquiryMergedRecommendConvertReqVo request) {
        log.info("询价合并卡转推荐开始，inquiryId={}，source={}，recommend={}", request.getInquiryId(),
                request.getSourceProductId(), request.getRecommendProductId());
        // 1. 锁定采购单，由已有推荐子卡确定母卡，并重验归属、空卡和候选状态。
        InqInquiryWriteContext write = guardService.lock(List.of(request.getInquiryId()));
        InqPurInquirySheet head = write.getPurchaseHeads().get(request.getInquiryId());
        requireHead(head);
        InqInquirySnapshot data = snapshotService.load(List.of(head.getInquiryId()), List.of(head.getSourceOrderId()));
        InqPurInquiryProductSpuRecommend recommend = requireEmptyRecommendation(data, head, request.getRecommendProductId());
        InqSaleInquiryProductSpu source = requireCandidate(data, request.getSourceProductId(), recommend.getInquiryProductId());
        InqSaleInquiryProductSpu parent = data.getProducts().get(recommend.getInquiryProductId());
        if (!Objects.equals(head.getInquiryId(), source.getPurInquiryId()) || !Objects.equals(head.getInquiryId(), parent.getPurInquiryId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        // 2. 填充已有推荐子卡，保留目标主键和母卡归属；随状态重算统一更新，不再插入子卡。
        fillRecommendation(source, recommend);
        moveQuotations(data, source.getInquiryProductId(), recommend.getId());
        data.getRecommendations().values().stream()
                .filter(row -> Objects.equals(row.getInquiryProductId(), source.getInquiryProductId()))
                .forEach(row -> row.setInquiryProductId(parent.getInquiryProductId()));
        moveFiles(data, source.getInquiryProductId(), recommend.getId());
        dataMapper.deleteProducts(List.of(source.getInquiryProductId()));
        data.getProducts().remove(source.getInquiryProductId());
        statusService.recalculate(head, data.getProducts().values(), data.getRecommendations().values(), data.getQuotations().values());
        write.getChangedInquiryIds().add(head.getInquiryId());
        // 3. 写标准操作日志，通知在事务提交后发送。
        notifyConvertedProduct(head, source, parent);
        log.info("询价合并卡转推荐成功，source={}，recommend={}", source.getInquiryProductId(), recommend.getId());
    }

    /**
     * 仅允许迁入本单空推荐子卡，防止覆盖已填写资料或重复使用已转换子卡。
     */
    private InqPurInquiryProductSpuRecommend requireEmptyRecommendation(InqInquirySnapshot data,
                                                                        InqPurInquirySheet head, Long recommendId) {
        InqPurInquiryProductSpuRecommend recommend = data.getRecommendations().get(recommendId);
        if (recommend == null || !Objects.equals(recommend.getInquiryId(), head.getInquiryId())
                || !Objects.equals(recommend.getOrgId(), head.getOrgId())
                || !Objects.equals(recommend.getTenantId(), head.getTenantId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        if (!Objects.equals(recommend.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
                || Objects.equals(recommend.getMergeFlag(), YesNoEnum.YES.getValue())
                || JHLongUtil.isNotNullOrZero(recommend.getPdId())
                || Stream.of(recommend.getPdCode(), recommend.getPdCnName(), recommend.getPdCnModel(), recommend.getSpecsCnName(),
                        recommend.getMeterUnitName(), recommend.getMeterUnitEnName(), recommend.getMeterUnitSymbol())
                .anyMatch(value -> value != null && !value.isBlank())
                || data.getQuotations().values().stream().anyMatch(row -> Objects.equals(row.getPdInfoId(), recommendId)
                && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SKU.getType()))
                || data.getFiles().values().stream().anyMatch(row -> Objects.equals(row.getObjId(), recommendId)
                && !Objects.equals(row.getObjType(), FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType()))) {
            throw new ServiceException(InqErrorCode.E92098);
        }
        return recommend;
    }

    private void fillRecommendation(InqSaleInquiryProductSpu source, InqPurInquiryProductSpuRecommend recommend) {
        recommend.setPdId(source.getPdId());
        recommend.setPdCode(source.getPdCode());
        recommend.setPdCnName(source.getPdCnName());
        recommend.setPdCnModel(source.getPdCnModel());
        recommend.setSpecsCnName(source.getSpecsCnName());
        recommend.setMeterUnitName(source.getMeterUnitName());
        recommend.setMeterUnitEnName(source.getMeterUnitEnName());
        recommend.setMeterUnitSymbol(source.getMeterUnitSymbol());
        recommend.setMergeFlag(YesNoEnum.YES.getValue());
    }

    private void moveQuotations(InqInquirySnapshot data, Long sourceId, Long recommendId) {
        List<InqPurInquiryProductQuotation> rows = data.getQuotations().values().stream()
                .filter(row -> Objects.equals(row.getPdInfoId(), sourceId)
                        && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())).toList();
        rows.forEach(row -> {
            row.setPdInfoId(recommendId);
            row.setSpuPdType(PdSpuSkuEnum.SKU.getType());
        });
        if (!rows.isEmpty()) {
            dataMapper.updateQuotations(rows);
        }
    }

    private void moveFiles(InqInquirySnapshot data, Long sourceId, Long recommendId) {
        List<SysFileRelated> files = data.getFiles().values().stream().filter(row -> !Objects.equals(row.getObjType(),
                FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())
                && Objects.equals(row.getObjId(), sourceId)).toList();
        if (!files.isEmpty()) {
            Map<Integer, BizFileReq> requests = new HashMap<>();
            for (SysFileRelated file : files) {
                file.setObjId(recommendId);
                BizFileReq request = requests.computeIfAbsent(file.getObjType(), type ->
                        new BizFileReq().withObjType(type).withObjId(recommendId));
                request.getUpdateFileList().add(file);
            }
            sysFileService.updateFileRelated(List.copyOf(requests.values()));
        }
    }

    private String display(InqSaleInquiryProductSpu row) {
        return Objects.toString(row.getPdCode(), "") + Objects.toString(row.getPdCnName(), "");
    }

    private void notifyConvertedProduct(InqPurInquirySheet head, InqSaleInquiryProductSpu source,
                                        InqSaleInquiryProductSpu parent) {
        SecurityUserInfo actor = SecurityUtil.getUser().getOriginalUser();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                chatMessageService.sendSaleInquiryChatMessage(head, actor,
                        display(source) + " -> " + display(parent), InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE);
            }
        });
    }

    private void requireHead(InqPurInquirySheet head) {
        accessService.requireScope(head);
        accessService.requireEditable(List.of(head.getInquiryId()));
        if (!Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                || !Objects.equals(head.getSheetStatus(), BizInquiryStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92090);
        }
    }

    private InqSaleInquiryProductSpu requireCandidate(InqInquirySnapshot data, Long sourceId, Long parentId) {
        InqSaleInquiryProductSpu source = data.getProducts().get(sourceId);
        InqSaleInquiryProductSpu parent = data.getProducts().get(parentId);
        // 转换写入口在锁后复核询价状态，避免陈旧候选覆盖销售已询价产品。
        if (source != null && !Boolean.FALSE.equals(source.getIsInquired())) {
            throw new ServiceException(InqErrorCode.E92105);
        }
        if (source == null || parent == null || Objects.equals(sourceId, parentId)
                || !Objects.equals(source.getMergeFlag(), YesNoEnum.YES.getValue())
                || !Objects.equals(source.getSaleIntervened(), YesNoEnum.NO.getValue())
                || Objects.equals(source.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                || Objects.equals(parent.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                || (JHLongUtil.isNotNullOrZero(source.getPdId())
                && Objects.equals(source.getPdId(), parent.getPdId()))
                || data.getQuotations().values().stream().anyMatch(row -> Objects.equals(row.getPdInfoId(), sourceId)
                && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                && data.getAdoptedQuotationIds().contains(row.getId()))) {
            throw new ServiceException(InqErrorCode.E92095);
        }
        Set<Long> identities = new HashSet<>();
        data.getRecommendations().values().stream().filter(row -> Objects.equals(row.getInquiryProductId(), parentId))
                .map(row -> row.getPdId()).filter(JHLongUtil::isNotNullOrZero).forEach(identities::add);
        if (JHLongUtil.isNotNullOrZero(source.getPdId()) && !identities.add(source.getPdId())) {
            throw new ServiceException(InqErrorCode.E92095);
        }
        data.getRecommendations().values().stream().filter(row -> Objects.equals(row.getInquiryProductId(), sourceId))
                .forEach(row -> {
                    if (JHLongUtil.isNotNullOrZero(row.getPdId()) && (!identities.add(row.getPdId())
                            || Objects.equals(row.getPdId(), parent.getPdId()))) {
                        throw new ServiceException(InqErrorCode.E92095);
                    }
                });
        return source;
    }
}
