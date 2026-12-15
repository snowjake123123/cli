package com.huake.erp.business.service.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.inq.InqInquiryCandidateMapper;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeCandidatePageReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergeCandidateRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 合并候选与轻量前置权限校验，不占业务锁、不分配业务主键或写流水。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryMergeQueryService {

    private final InqInquiryCandidateMapper candidateMapper;
    private final InqInquiryDataMapper dataMapper;
    private final InqInquiryWriteMapper writeMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquiryMergePlanService planService;

    /**
     * 校验当前采购询价单是否允许打开合并选择。
     *
     * @param inquiryId 当前采购询价单
     * @return 校验通过标志
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public boolean checkMerge(Long inquiryId) {
        requireMergeHead(inquiryId);
        return true;
    }

    /**
     * 校验合并入口及已选单据的方向、状态、权限和产品归属冲突。
     *
     * @param request 仅保留单或有序来源单与保留单
     * @return 校验通过标志
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public boolean checkMergeBatch(InqPurInquiryMergeReqVo request) {
        int sourceCount = request == null || request.getSourceInquiryIds() == null ? 0 : request.getSourceInquiryIds().size();
        Long targetId = request == null ? null : request.getTargetInquiryId();
        log.info("询价合并前置校验开始，target={}，sourceCount={}", targetId, sourceCount);
        // 1. 来源列表为空表示详情入口校验，只验证当前单能否发起合并。
        if (request == null || request.getTargetInquiryId() == null || request.getTargetInquiryId() <= 0) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        List<Long> sourceIds = request.getSourceInquiryIds();
        if (sourceIds == null || sourceIds.isEmpty()) {
            requireMergeHead(request.getTargetInquiryId());
            log.info("询价合并详情入口校验通过，target={}", request.getTargetInquiryId());
            return true;
        }
        // 2. 校验已选单据头，确保仅对有权限且状态有效的组合读取产品资料。
        if (sourceIds.size() > 100 || sourceIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        List<Long> ids = new ArrayList<>(sourceIds);
        ids.add(request.getTargetInquiryId());
        if (ids.stream().distinct().count() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        List<InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(ids);
        if (heads.size() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        heads.forEach(accessService::requireScope);
        Map<Long, InqPurInquirySheet> headMap = heads.stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        List<InqPurInquirySheet> sources = sourceIds.stream().map(headMap::get).toList();
        InqPurInquirySheet target = headMap.get(request.getTargetInquiryId());
        validateMergeDirection(sources, target);
        accessService.requireMergePermission(heads);
        accessService.requireEditable(ids);
        validateMergeState(sources, target);
        // 3. 复用合并计划的产品匹配规则，提前拦截报价归属不明确的组合。
        List<Long> saleIds = JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                ? List.of(target.getSourceOrderId()) : List.of();
        InqInquirySnapshot productSnapshot = new InqInquirySnapshot();
        dataMapper.products(ids, saleIds).forEach(row ->
                productSnapshot.getProducts().put(row.getInquiryProductId(), row));
        dataMapper.recommendations(ids).forEach(row ->
                productSnapshot.getRecommendations().put(row.getId(), row));
        planService.validateAmbiguousProductOwnership(sources, target, productSnapshot);
        log.info("询价合并组合前置校验通过，target={}，sourceCount={}", target.getInquiryId(), sources.size());
        return true;
    }

    /**
     * 确认来源只能是手动新增单，保留单只能是未完成销售生成单或手动新增单。
     *
     * @param sources 请求顺序的来源单
     * @param target  唯一保留单
     */
    private void validateMergeDirection(List<InqPurInquirySheet> sources, InqPurInquirySheet target) {
        boolean manualTarget = Objects.equals(target.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        boolean salesTarget = Objects.equals(target.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue());
        if (!manualTarget && !salesTarget) {
            throw new ServiceException(InqErrorCode.E92090);
        }
        if (sources.stream().anyMatch(source -> !Objects.equals(source.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()))) {
            throw new ServiceException(InqErrorCode.E92090);
        }
    }

    /**
     * 校验选中单据的状态、制单人数据及手动单之间的制单人一致性。
     *
     * @param sources 请求顺序的来源单
     * @param target  唯一保留单
     */
    private void validateMergeState(List<InqPurInquirySheet> sources, InqPurInquirySheet target) {
        boolean manualTarget = Objects.equals(target.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        boolean salesTarget = Objects.equals(target.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue());
        if (sources.stream().anyMatch(source -> !JHLongUtil.isNotNullOrZero(source.getPreparedBy()))) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        if (sources.stream().anyMatch(source -> Objects.equals(source.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        if (salesTarget && Objects.equals(target.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        if (salesTarget && !Objects.equals(target.getSheetStatus(), BizInquiryStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92090);
        }
        if (manualTarget && Objects.equals(target.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        if (manualTarget && sources.stream().anyMatch(source -> !Objects.equals(source.getPreparedBy(), target.getPreparedBy()))) {
            throw new ServiceException(InqErrorCode.E92090);
        }
    }

    /**
     * 数据库分页查询允许组合的候选；执行仍重新检查全部条件。
     *
     * @param query 当前询价及分页
     * @return 精简候选分页
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<InqPurInquiryMergeCandidateRespVo> candidates(InqPurInquiryMergeCandidatePageReqVo query) {
        InqPurInquirySheet head = requireMergeHead(query.getCurrentInquiryId());
        if (query.getPageNum() == null || query.getPageNum() < 1 || query.getPageSize() == null
                || query.getPageSize() < 1 || query.getPageSize() > 100
                || (query.getSource() != null && !List.of(InqPurInquirySourceEnum.SALES_GENERATED.getValue(),
                InqPurInquirySourceEnum.MANUAL.getValue()).contains(query.getSource()))) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Page<InqPurInquiryMergeCandidateRespVo> page = candidateMapper.mergeCandidates(new Page<>(query.getPageNum(), query.getPageSize()), query, head,
                accessService.currentUserIds(), SecurityUtil.getUser().isOrgGeneralManager());
        fillPeople(page.getRecords());
        return page;
    }

    private InqPurInquirySheet requireMergeHead(Long inquiryId) {
        List<InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(List.of(inquiryId));
        if (heads.size() != 1) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        InqPurInquirySheet head = heads.get(0);
        accessService.requireScope(head);
        boolean manual = Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        boolean salesGenerated = Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue());
        if (!manual && !salesGenerated) {
            throw new ServiceException(InqErrorCode.E92090);
        }
        accessService.requireMergePermission(List.of(head));
        if (Objects.equals(head.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        if (manual) {
            return head;
        }

        if (!Objects.equals(head.getSheetStatus(), BizInquiryStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92090);
        }
        return head;
    }

    private void fillPeople(List<InqPurInquiryMergeCandidateRespVo> records) {
        if (records.isEmpty()) {
            return;
        }
        // 仅补充已鉴权当前页的摘要，一次批量读取，避免逐单访问数据库。
        List<Long> ids = records.stream().map(InqPurInquiryMergeCandidateRespVo::getInquiryId).toList();
        Map<Long, Map<String, Set<String>>> names = new LinkedHashMap<>();
        for (Map<String, Object> row : candidateMapper.candidatePeople(ids)) {
            String name = (String) row.get("user_name");
            if (name == null || name.isBlank()) {
                continue;
            }
            long id = ((Number) row.get("inquiry_id")).longValue();
            String type = (String) row.get("person_type");
            names.computeIfAbsent(id, key -> new LinkedHashMap<>())
                    .computeIfAbsent(type, key -> new LinkedHashSet<>()).add(name);
        }
        for (InqPurInquiryMergeCandidateRespVo record : records) {
            Map<String, Set<String>> people = names.getOrDefault(record.getInquiryId(), Map.of());
            record.setParticipantNames(String.join(",", people.getOrDefault("participant", Set.of())));
            record.setResponsiblePersons(String.join(",", people.getOrDefault("responsible", Set.of())));
        }
    }

}
