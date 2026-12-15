package com.huake.erp.business.service.change;

import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.internal.model.SaleChangeQuantityFacts;
import com.huake.erp.business.internal.model.SaleChangeEntryLine;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.dao.WmsOutQualityInspectionProductMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 防止同一销售订单的数量变更与供货占用、入库、分配、拣货或出库同时执行。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeQuantityGateService {

    @Resource
    private SagaCoordinatorService sagaService;
    @Lazy
    @Resource
    private BizSaleChangeQuantityGateService currentRead;
    @Resource
    private WmsInvoiceBaseMapper invoiceMapper;
    @Resource
    private WmsOutQualityInspectionMapper inspectionMapper;
    @Resource
    private WmsOutQualityInspectionProductMapper inspectionProductMapper;
    @Resource
    private BizSaleChangeQuantityMapper quantityMapper;
    @Resource
    private BizDomesticOrderBaseMapper domesticMapper;
    @Resource
    private BizExportOrderBaseMapper exportMapper;
    @Lazy
    @Resource
    private BizSaleChangeSupplyFactService supplyService;

    /**
     * 在当前事务中取得销售订单锁，检查是否已有未结束的销售变更任务；事务结束后释放锁。
     *
     * @param saleIds 根据关联业务单据查得的销售订单ID集合
     */
    public void holdSales(Collection<Long> saleIds) {
        List<Long> ids = saleIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().sorted().toList();
        if (ids.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("销售来源锁必须在业务事务中持有至提交");
        }
        BizSourceOrderLockUtil.executeWithSourceLocks(ids, () -> currentRead.rejectActiveSales(ids, null));
    }

    /**
     * 登记供货或仓库操作前，检查关联销售订单是否正在变更或仍有未结束的数量处理任务。销售订单ID由关联业务单据查询得到。
     *
     * @param saleIds 根据关联业务单据查得的销售订单ID集合
     */
    public void holdFulfillment(Collection<Long> saleIds) {
        List<Long> ids = saleIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().sorted().toList();
        holdSales(ids);
        if (ids.isEmpty()) {
            return;
        }
        currentRead.verifyFrozenSales(ids);
    }

    /**
     * 暂时挂起外层事务，查询销售订单当前是否处于变更中，避免读到事务开始时的旧状态；外层事务继续持有销售订单锁。
     *
     * @param ids 调用方已取得锁的销售订单ID集合
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public void verifyFrozenSales(List<Long> ids) {
        boolean domesticFrozen = domesticMapper.selectCount(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, ids)
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.CHANGE_ING.getValue())) > 0;
        boolean exportFrozen = exportMapper.selectCount(new LambdaQueryWrapper<BizExportOrderBase>()
                .in(BizExportOrderBase::getId, ids)
                .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.CHANGE_ING.getValue())) > 0;
        if (domesticFrozen || exportFrozen) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 查询供货计划关联的销售订单，取得销售订单锁，并检查是否正在变更或有未结束的数量处理任务。
     *
     * @param ids 供货计划主键集合
     */
    public void holdPlans(List<Long> ids) {
        if (!ids.isEmpty()) {
            holdSources(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), ids);
        }
    }

    /**
     * 查询采购订单关联的销售订单，取得销售订单锁，并检查是否正在变更或有未结束的数量处理任务。
     *
     * @param ids 采购主键集合
     */
    public void holdPurchases(List<Long> ids) {
        if (!ids.isEmpty()) {
            holdSources(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), ids);
        }
    }

    /**
     * 查询出运计划单关联的销售订单，取得销售订单锁，并检查是否正在变更或有未结束的数量处理任务。
     *
     * @param ids 出运主键集合
     */
    public void holdInvoices(List<Long> ids) {
        if (!ids.isEmpty()) {
            holdSources(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), ids);
        }
    }

    /**
     * 查询拣配单关联的销售订单，取得销售订单锁，并检查是否正在变更或有未结束的数量处理任务。
     *
     * @param ids 拣配主键集合
     */
    public void holdPackings(List<Long> ids) {
        if (!ids.isEmpty()) {
            holdSources(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), ids);
        }
    }

    /**
     * 出库检验的写操作与同源销售变更串行；已审批的销售变更任务活跃期间禁止更新检验快照。
     *
     * @param inspectionId 服务端检验单主键
     */
    public void holdPackingInspection(Long inspectionId) {
        if (JHLongUtil.isNotNullOrZero(inspectionId)) {
            holdSales(currentRead.resolvePackingInspectionSales(inspectionId));
        }
    }

    /**
     * 在业务事务开始读取检验行前，独立读取其拣配销售来源。
     *
     * @param inspectionId 检验单主键
     * @return 普通拣配关联的销售主键
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public List<Long> resolvePackingInspectionSales(Long inspectionId) {
        WmsOutQualityInspection inspection = inspectionMapper.selectById(inspectionId);
        if (inspection == null || !Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return List.of();
        }
        List<Long> ids = inspectionProductMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                        .eq(WmsOutQualityInspectionProduct::getInspectionId, inspectionId)).stream()
                .map(WmsOutQualityInspectionProduct::getSourceBillId).filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        return ids.isEmpty() ? List.of() : resolveSales(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), ids);
    }

    /**
     * 采购、生产和委外入库需查询关联销售订单并检查是否正在变更；其他入库类型使用原业务校验。
     *
     * @param type 入库业务类型
     * @param ids 入库主键集合
     */
    public void holdEntries(Integer type, List<Long> ids) {
        if (resolveEntryKind(type) != null) {
            holdSources(type, ids);
        }
    }

    /**
     * 加锁前查询关联销售订单，加锁后再次核对；等待锁期间关联销售发生变化时停止处理，避免锁错订单。
     */
    private void holdSources(Integer type, List<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        List<Long> before = currentRead.resolveSales(type, ids).stream().distinct().sorted().toList();
        holdFulfillment(before);
        List<Long> after = currentRead.resolveSales(type, ids).stream().distinct().sorted().toList();
        if (!before.equals(after)) {
            throw inconsistent(ids, "持锁期间销售来源已变化");
        }
    }

    /**
     * 挂起外层事务后查询单据当前关联的销售订单，避免使用等待锁之前读到的旧关联关系。
     *
     * @param type 服务端确定的单据类型
     * @param ids 服务端读取的原单据ID集合
     * @return 数据库中各单据当前关联的销售订单ID集合
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public List<Long> resolveSales(Integer type, List<Long> ids) {
        log.debug("查询业务单据关联的销售订单，type={}，ids={}", type, ids);
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        if (Objects.equals(type, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            return quantityMapper.selectPlanSales(ids, orgId);
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            return quantityMapper.selectPurchaseSales(ids, orgId);
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            return quantityMapper.selectInvoiceSales(ids, orgId);
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return quantityMapper.selectPackingSales(ids, orgId);
        }
        Integer kind = resolveEntryKind(type);
        if (kind == null) {
            throw inconsistent(type, "不支持的来源业务类型");
        }
        return quantityMapper.selectEntrySales(ids, kind, orgId);
    }

    /**
     * 将入库单据类型转换为销售来源查询的分类。
     *
     * @param type 入库单据类型
     * @return 采购为 1，生产为 2，委外为 5，其他类型返回 null
     */
    private Integer resolveEntryKind(Integer type) {
        if (Objects.equals(type, BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
            return 1;
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            return 2;
        }
        if (Objects.equals(type, BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            return 5;
        }
        return null;
    }

    /**
     * 取得销售订单锁后，检查是否存在其他未结束的销售变更任务。只有内部处理步骤可以排除自身任务，外部接口不能传入排除参数。
     *
     * @param saleIds 根据关联业务单据查得的销售订单ID集合
     * @param excludeSagaId 当前内部步骤所属任务ID，不排除时为空
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public void rejectActiveSales(Collection<Long> saleIds, Long excludeSagaId) {
        List<Long> ids = saleIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<SagaInstance> query = new LambdaQueryWrapper<SagaInstance>()
                .in(SagaInstance::getBusinessType, List.of(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .in(SagaInstance::getRootBusinessId, ids)
                .eq(SagaInstance::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .isNotNull(SagaInstance::getActiveBusinessKey);
        if (JHLongUtil.isNotNullOrZero(excludeSagaId)) {
            query.ne(SagaInstance::getId, excludeSagaId);
        }
        if (sagaService.count(query) > 0) {
            log.info("销售数量变更任务尚未结束，拒绝本次操作，saleIds={}，excludeSagaId={}", ids, excludeSagaId);
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 登记销售数量变更前，检查关联供货计划、入库和出库处理是否全部结束，避免销售冻结后阻止旧操作完成。
     *
     * @param saleType 原销售类型
     * @param saleId 原销售订单ID
     * @param facts 本次已批量读取的供货、入库及出运来源数据
     * @param excludeSagaId 当前内部处理任务ID，检查时排除自身
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public void rejectOriginalTasks(Integer saleType, Long saleId, SaleChangeQuantityFacts facts, Long excludeSagaId) {
        log.debug("检查销售关联的供货占用、入库和出库任务是否结束，saleType={}，saleId={}，excludeSagaId={}", saleType, saleId, excludeSagaId);
        rejectActiveSales(List.of(saleId), excludeSagaId);
        List<Long> planIds = facts.supply().plans().stream().map(plan -> plan.getId()).toList();
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), planIds, excludeSagaId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        checkEntries(facts, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), excludeSagaId);
        checkEntries(facts, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), excludeSagaId);
        checkEntries(facts, BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), excludeSagaId);
        List<Long> invoiceIds = invoiceMapper.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getSourceOrderId, saleId).eq(WmsInvoiceBase::getSourceOrderType, saleType)
                .eq(WmsInvoiceBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())).stream()
                .map(WmsInvoiceBase::getInvoiceId).toList();
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoiceIds, excludeSagaId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 冻结销售订单前，批量检查关联供货占用、入库和出库任务是否结束；含失败待重试的任务也需先处理完。
     *
     * @param saleType 已核对的销售订单类型
     * @param saleId 已核对的销售订单ID
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public void rejectOriginalSale(Integer saleType, Long saleId) {
        rejectOriginalTasks(saleType, saleId, new SaleChangeQuantityFacts(supplyService.load(saleType, saleId),
                List.of(), List.of(), List.of(), List.of()), null);
    }

    /**
     * 按入库单ID检查是否存在尚未结束的入库处理任务。
     */
    private void checkEntries(SaleChangeQuantityFacts facts, Integer type, Long excludeSagaId) {
        List<Long> ids = facts.supply().entries().stream().filter(line -> type.equals(line.entryType()))
                .map(SaleChangeEntryLine::entryId).distinct().collect(Collectors.toList());
        if (sagaService.existsActiveSaga(type, ids, excludeSagaId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
