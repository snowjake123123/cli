package com.huake.erp.business.service.inq;

import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.service.inq.model.InqLegacyWriteScope;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 询价旧入口最外层 RC 代理事务，嵌套调用复用已锁集合。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqLegacyWriteTransactionService {

    private static final Object CONTEXT_KEY = InqLegacyWriteTransactionService.class;
    private final InqInquiryWriteMapper writeMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquiryWriteGuardService guardService;
    private final InqInquirySnapshotService snapshotService;
    private final InqLegacyWriteValidationService validationService;

    /**
     * 写前锁齐头并重验所属，失败返回也转换为异常以保证已发生写入回滚。
     *
     * @param scope       请求发现范围
     * @param declaration 旧业务入口声明
     * @param invocation  受代理原业务
     * @return 原业务响应
     * @throws Throwable 业务异常
     */
    @Transactional(rollbackFor = Throwable.class, isolation = Isolation.READ_COMMITTED)
    public Object execute(InqLegacyWriteScope scope, InqAggregateWrite declaration, ProceedingJoinPoint invocation) throws Throwable {
        // 1. 嵌套旧入口只能使用外层已持锁集合，禁止边写边补头锁。
        discover(scope);
        InqInquiryWriteContext existing = current();
        if (existing != null) {
            registerGeneratedHeads(existing);
            requireContained(scope, existing);
            accessService.validateFileRequests(scope, existing, snapshot(existing));
            return requireSuccess(invocation.proceed());
        }
        InqInquiryWriteContext write = lock(scope);
        discover(scope);
        requireContained(scope, write);
        requireWritableHeads(declaration, write);
        InqInquirySnapshot before = snapshot(write);
        accessService.validateFileRequests(scope, write, before);
        requireAdoptions(scope, write, before);
        TransactionSynchronizationManager.bindResource(CONTEXT_KEY, write);
        try {
            // 2. 原业务及所有内部 helper 在同一事务，最终态校验通过后提交。
            Object result = requireSuccess(invocation.proceed());
            registerGeneratedHeads(write);
            InqInquirySnapshot after = snapshot(write);
            validationService.validateAndMark(write, before, after, declaration);
            log.debug("询价旧入口统一收尾，method={}，changed={}", invocation.getSignature().getName(), write.getChangedInquiryIds());
            return validationService.response(result, write);
        } finally {
            TransactionSynchronizationManager.unbindResource(CONTEXT_KEY);
        }
    }

    /**
     * 仅当前事务可复用询价锁上下文，文件及内部业务不得伪造。
     *
     * @return 外层上下文或空
     */
    public InqInquiryWriteContext current() {
        return (InqInquiryWriteContext) TransactionSynchronizationManager.getResource(CONTEXT_KEY);
    }

    private void discover(InqLegacyWriteScope scope) {
        accessService.discoverFileOwners(scope);
        if (!scope.getBillIds().isEmpty()) {
            writeMapper.relationsByBills(scope.getBillIds(), scope.getBillType())
                    .forEach(relation -> scope.getSaleIds().add(relation.getInquiryId()));
        }
        List<Map<String, Object>> owners = writeMapper.discoverOwners(scope.getProductIds(), scope.getRecommendationIds(),
                scope.getQuotationIds(), scope.getDemandIds());
        int expected = scope.getProductIds().size() + scope.getRecommendationIds().size()
                + scope.getQuotationIds().size() + scope.getDemandIds().size();
        if (owners.size() != expected) {
            throw new ServiceException(InqErrorCode.E92098);
        }
        owners.forEach(owner -> {
            add(scope.getPurchaseIds(), owner.get("purchase_id"));
            add(scope.getSaleIds(), owner.get("sale_id"));
        });
    }

    private void requireAdoptions(InqLegacyWriteScope scope, InqInquiryWriteContext write, InqInquirySnapshot data) {
        if (scope.getAdoptions().isEmpty()) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> allowed = new HashSet<>(writeMapper.adoptableQuotationIds(scope.getQuotationIds(), accessService.currentUserIds(),
                simpleUser.getOrgId(), SecurityUtil.getUser().isOrgGeneralManager()));
        if (!allowed.containsAll(scope.getQuotationIds())) {
            throw new ServiceException(InqErrorCode.E92095);
        }
        for (BizGenerateInquiryQuotationVo adoption : scope.getAdoptions()) {
            InqPurInquiryProductQuotation quote = data.getQuotations().get(adoption.getId());
            InqPurInquirySheet head = quote == null ? null : write.getPurchaseHeads().get(quote.getInquiryId());
            if (head == null || !Objects.equals(head.getSourceOrderId(), adoption.getInquiryId())
                    || !Objects.equals(adoption.getBillType(), scope.getBillType())) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
    }

    private InqInquiryWriteContext lock(InqLegacyWriteScope scope) {
        // 锁前的采购头只用于发现全部销售头；锁后再读取参与决策。
        if (!scope.getPurchaseIds().isEmpty()) {
            List<InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(scope.getPurchaseIds());
            if (heads.size() != scope.getPurchaseIds().size()) {
                throw new ServiceException(InqErrorCode.E92003);
            }
            heads.forEach(head -> {
                accessService.requireScope(head);
                add(scope.getSaleIds(), head.getSourceOrderId());
            });
        }
        List<InqSaleInquiry> sales = scope.getSaleIds().isEmpty() ? List.of() : writeMapper.lockSaleHeads(scope.getSaleIds());
        if (sales.size() != scope.getSaleIds().size()) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        sales.forEach(head -> {
            accessService.requireSaleScope(head);
            add(scope.getPurchaseIds(), head.getPurInquiryId());
        });
        InqInquiryWriteContext write = scope.getPurchaseIds().isEmpty() ? new InqInquiryWriteContext() : guardService.lock(scope.getPurchaseIds());
        sales.forEach(head -> write.getSaleHeads().put(head.getInquiryId(), head));
        return write;
    }

    private void requireWritableHeads(InqAggregateWrite declaration, InqInquiryWriteContext write) {
        for (InqPurInquirySheet head : write.getPurchaseHeads().values()) {
            if (Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                if (!declaration.allowPersonalReference()) {
                    throw new ServiceException(InqErrorCode.E92089);
                }
                accessService.requirePersonal(head);
            }
        }
    }

    private void requireContained(InqLegacyWriteScope scope, InqInquiryWriteContext write) {
        if (!write.getPurchaseHeads().keySet().containsAll(scope.getPurchaseIds()) || !write.getSaleHeads().keySet().containsAll(scope.getSaleIds())) {
            throw new ServiceException(InqErrorCode.E92098);
        }
    }

    /**
     * 销售新建流程在插入新头后登记，仅接收服务端本事务刚生成的身份。
     *
     * @param head 服务端已插入的销售头
     */
    public void registerCreatedSale(InqSaleInquiry head) {
        InqInquiryWriteContext write = current();
        if (write == null || write.getSaleHeads().containsKey(head.getInquiryId())) {
            throw new IllegalStateException("New inquiry sale head requires its creation boundary");
        }
        accessService.requireSaleScope(head);
        write.getSaleHeads().put(head.getInquiryId(), head);
    }

    private void registerGeneratedHeads(InqInquiryWriteContext write) {
        if (write.getSaleHeads().isEmpty()) {
            return;
        }
        // 首次生成是唯一例外：销售头原本未关联采购，且从进入业务前已持有该销售头锁。
        List<InqSaleInquiry> sales = writeMapper.lockSaleHeads(write.getSaleHeads().keySet());
        List<Long> generated = sales.stream().filter(head -> !JHLongUtil.isNotNullOrZero(
                        write.getSaleHeads().get(head.getInquiryId()).getPurInquiryId()))
                .map(InqSaleInquiry::getPurInquiryId).filter(JHLongUtil::isNotNullOrZero)
                .filter(id -> !write.getPurchaseHeads().containsKey(id)).distinct().toList();
        if (!generated.isEmpty()) {
            InqInquiryWriteContext added = guardService.lock(generated);
            write.getPurchaseHeads().putAll(added.getPurchaseHeads());
            write.getNewInquiryIds().addAll(generated);
        }
    }

    private InqInquirySnapshot snapshot(InqInquiryWriteContext write) {
        return write.getPurchaseHeads().isEmpty() && write.getSaleHeads().isEmpty() ? new InqInquirySnapshot()
                : snapshotService.load(write.getPurchaseHeads().keySet(), write.getSaleHeads().keySet());
    }

    private Object requireSuccess(Object result) {
        if (result instanceof BaseResult<?> response && !response.isSuccess()) {
            throw new ServiceException(response.errorCode(), response.getArgs());
        }
        return result;
    }

    private void add(Collection<Long> ids, Object value) {
        if (value == null) {
            return;
        }
        Long id = value instanceof Number number ? number.longValue() : Long.valueOf(value.toString());
        if (JHLongUtil.isNotNullOrZero(id)) {
            ids.add(id);
        }
    }
}
