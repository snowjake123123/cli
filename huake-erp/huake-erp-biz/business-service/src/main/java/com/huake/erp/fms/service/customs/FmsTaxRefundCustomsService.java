package com.huake.erp.fms.service.customs;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsItem;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsMatchDetail;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsStatusLog;
import com.huake.erp.fms.customs.enums.CustomsMatchStatusEnum;
import com.huake.erp.fms.customs.vo.req.CustomsAllocationPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsAllocationSaveReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationDetailReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationRemarkUpdateReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationRematchReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationTradeModeVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualMatchSaveReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualSalesOrderPageReqVo;
import com.huake.erp.fms.customs.vo.resp.CustomsAllocationRowRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationDetailRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationPageRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsIdNameRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsItemMatchQuantityRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsItemRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsManualMatchRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsManualSalesOrderRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsMatchCandidateRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsPurchaseOrderGroupRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentSimpleRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsSalesOrderGroupRespVo;
import com.huake.erp.fms.dao.CustomsMatchCandidateMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsMatchDetailMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsSalesOrderRelMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsStatusLogMapper;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 电子报关单查询、重新匹配和配单保存服务。
 * 所有主键均在当前组织范围内校验，避免前端传入组织 ID 越权访问。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Service
public class FmsTaxRefundCustomsService {
    /**
     * 退税率上限，单位：百分比。
     */
    private static final BigDecimal MAX_TAX_REBATE_RATE = new BigDecimal("100");

    /**
     * 退税申报批次关联类型，由退税申报单导入写入 fms_tax_refund_customs_declaration_batch。
     */
    private static final String TAX_REFUND_DECLARATION_BATCH = "TAX_REFUND_DECLARATION_BATCH";

    @Resource
    private FmsTaxRefundCustomsDeclarationMapper declarationMapper;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService materialTriggerService;
    @Resource
    private FmsTaxRefundCustomsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsMatchDetailMapper matchDetailMapper;
    @Resource
    private FmsTaxRefundCustomsMatchService matchService;
    @Resource
    private FmsTaxRefundCustomsRecordService recordService;
    @Resource
    private FmsTaxRefundCustomsRelatedDocumentService relatedDocumentService;
    @Resource
    private FmsTaxRefundCustomsSalesOrderRelService salesOrderRelService;
    @Resource
    private FmsTaxRefundCustomsDeclarationBatchService declarationBatchService;
    @Resource
    private FmsTaxRefundCustomsSalesOrderRelMapper salesOrderRelMapper;
    @Resource
    private FmsTaxRefundCustomsStatusLogMapper statusLogMapper;
    @Resource
    private CustomsMatchCandidateMapper candidateMapper;
    @Resource
    private CustomsStockEntrySourceResolver stockEntrySourceResolver;
    @Resource
    private SysDictTypeService dictTypeService;

    public Page<CustomsDeclarationPageRespVo> page(CustomsDeclarationPageReqVo req) {
        normalizePageRequest(req);
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<CustomsDeclarationPageRespVo> result = declarationMapper.findPage(req,
                new Page<>(safePage(req), safeSize(req)));
        enrichRelatedDocuments(result.getRecords(), req.getOrgId());
        enrichSalesOrderSnapshots(result.getRecords(), req.getOrgId());
        enrichTaxRefundBatches(result.getRecords(), req.getOrgId());
        if (result.getRecords() != null) {
            Map<String, String> tradeModeMap = customsTradeI18nMap();
            for (CustomsDeclarationPageRespVo record : result.getRecords()) {
                String tradeModeCode = record.getTradeMode();
                record.setTradeModeCode(tradeModeCode);
                record.setTradeMode(tradeModeName(tradeModeMap, tradeModeCode));
            }
        }
        return result;
    }

    /**
     * 客户漏斗，筛选条件与报关单列表完全一致。
     */
    public Page<DownListVo> customerFunnel(CustomsDeclarationPageReqVo req) {
        return funnelPage(req, declarationMapper::customerFunnel);
    }

    /**
     * 销售制单人漏斗，筛选条件与报关单列表完全一致。
     */
    public Page<DownListVo> salesPreparedFunnel(CustomsDeclarationPageReqVo req) {
        return funnelPage(req, declarationMapper::salesPreparedFunnel);
    }

    /**
     * 监管方式漏斗，筛选条件与报关单列表完全一致。
     *
     * <p>返回结构给前端 DynamicFilter 用：{@code id} 保留监管方式代码（筛选用），
     * {@code value} 换成当前语言环境的监管方式名称用于展示（如 一般贸易 / General Trade）。</p>
     */
    public Page<CustomsDeclarationTradeModeVo> tradeModeFunnel(CustomsDeclarationPageReqVo req) {
        Page<CustomsDeclarationTradeModeVo> result = funnelPage(req, declarationMapper::tradeModeFunnel);
        if (result.getRecords() != null) {
            Map<String, String> tradeModeMap = customsTradeI18nMap();
            for (CustomsDeclarationTradeModeVo item : result.getRecords()) {
                item.setValue(tradeModeName(tradeModeMap, item.getValue()));
            }
        }
        return result;
    }

    /**
     * 创建人漏斗，筛选条件与报关单列表完全一致。
     */
    public Page<SysUserListVo> createUserFunnel(CustomsDeclarationPageReqVo req) {
        normalizePageRequest(req);
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return declarationMapper.createUserFunnel(req, new Page<>(safePage(req), safeSize(req)));
    }

    /**
     * 手动匹配销售订单选择页。订单查询使用同一组织和数据权限范围，
     * 但不按订单状态过滤，避免把可人工确认的历史出口订单提前排除。
     */
    public Page<CustomsManualSalesOrderRespVo> manualSalesOrderPage(CustomsManualSalesOrderPageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        declarationMapper.selectByIdsAndOrg(user.getOrgId(), List.of(req.getCustomsId())).stream()
                .findFirst().orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));
        req.setOrgId(user.getOrgId());
        return salesOrderRelMapper.pageSalesOrders(
                new Page<>(manualSafePage(req), manualSafeSize(req)), req);
    }

    /**
     * 按原始 XML 合同协议号保存人工选择的销售订单。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CustomsManualMatchRespVo> manualMatch(CustomsManualMatchSaveReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(req.getSalesOrders())) {
            return BaseResult.ofFail(FmsErrorCode.E70835);
        }

        FmsTaxRefundCustomsDeclaration declaration = declarationMapper
                .lockByIdsAndOrg(user.getTenantId(), user.getOrgId(), List.of(req.getCustomsId())).stream().findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));

        // 同一请求号只返回第一次请求对应的当前结果，避免重复清理并重建关联数据。
        if (findManualMatchLog(user.getOrgId(), declaration.getId(), req.getRequestNo()) != null) {
            return BaseResult.ofSuccess(buildManualMatchResponse(declaration, user));
        }
        if (declaration.getDeclarationStatus() != null && declaration.getDeclarationStatus() > 0) {
            throw new ServiceException(FmsErrorCode.E70830);
        }
        if (!Objects.equals(declaration.getVersion(), req.getVersion())) {
            throw new ServiceException(FmsErrorCode.E70829);
        }

        Integer beforeStatus = declaration.getMatchStatus();
        List<FmsTaxRefundCustomsSalesOrderRel> previous =
                salesOrderRelMapper.selectByDeclarationId(user.getOrgId(), declaration.getId());
        List<FmsTaxRefundCustomsSalesOrderRel> relations =
                salesOrderRelService.matchManually(declaration, previous, req, user);
        Set<Long> selectedOrderIds = req.getSalesOrders().stream()
                .map(CustomsManualMatchSaveReqVo.SalesOrder::getSaleOrderId).collect(Collectors.toSet());
        int status = refreshOrderMatches(declaration, relations, selectedOrderIds, false, user);
        if (declarationMapper.updateManualMatchInfoByVersion(declaration, req.getVersion()) == 0) {
            throw new ServiceException(FmsErrorCode.E70829);
        }
        recordService.writeLog(declaration, "MANUAL_MATCH", beforeStatus, status, null,
                req.getRequestNo(), "MANUAL_MATCH", user);
        // ── 触发点 3（8 类资料同步）：手动匹配改变销售合同/采购合同/进项发票/收汇凭证/运单 5 类
        // 的链路源头——若该报关单号已在备案库则逐票重建同步关联附件（未登记票天然 no-op）
        materialTriggerService.syncOnCustomsDeclarationMatched(List.of(declaration.getCustomsNo()));
        return BaseResult.ofSuccess(buildManualMatchResponse(declaration, user));
    }

    /**
     * 修改报关单备注，使用主表版本号避免覆盖他人修改。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateRemark(CustomsDeclarationRemarkUpdateReqVo req) {
        if (Objects.isNull(req) || Objects.isNull(req.getId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsTaxRefundCustomsDeclaration declaration = declarationMapper.selectByIdsAndOrg(user.getOrgId(),
                        List.of(req.getId())).stream().findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));
        int updated = declarationMapper.updateRemark(req.getId(), user.getOrgId(),
                req.getRemark(), user.getUserId());
        if (updated == 0) {
            throw new ServiceException(FmsErrorCode.E70829);
        }
        return BaseResult.ofSuccess();
    }

    private FmsTaxRefundCustomsStatusLog findManualMatchLog(Long orgId, Long declarationId, String requestNo) {
        if (CharSequenceUtil.isBlank(requestNo)) {
            return null;
        }
        return statusLogMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundCustomsStatusLog>()
                        .eq(FmsTaxRefundCustomsStatusLog::getOrgId, orgId)
                        .eq(FmsTaxRefundCustomsStatusLog::getBizId, declarationId)
                        .eq(FmsTaxRefundCustomsStatusLog::getRequestNo, requestNo)
                        .eq(FmsTaxRefundCustomsStatusLog::getActionType, "MANUAL_MATCH")
                        .eq(FmsTaxRefundCustomsStatusLog::getDeleteFlag, 0)
                        .last("limit 1"))
                .stream().findFirst().orElse(null);
    }

    private CustomsManualMatchRespVo buildManualMatchResponse(
            FmsTaxRefundCustomsDeclaration declaration,
            SecurityUserInfo user) {
        List<CustomsRelatedDocumentRespVo> relations = relatedDocumentService.listByDeclarationId(
                user.getOrgId(), declaration.getId());
        List<CustomsAllocationRowRespVo> allocations = matchDetailMapper.selectByDeclarationId(
                user.getOrgId(), declaration.getId());
        List<FmsTaxRefundCustomsSalesOrderRel> manualRelations = salesOrderRelMapper.selectByDeclarationId(
                user.getOrgId(), declaration.getId());
        CustomsDeclarationRespVo declarationResp = toDeclarationResp(declaration);
        CustomsManualMatchRespVo response = new CustomsManualMatchRespVo();
        response.setDeclarationId(declaration.getId());
        response.setMatchStatus(declaration.getMatchStatus());
        response.setSalesOrderCount((int) manualRelations.stream().filter(rel -> rel.getSalesOrderId() != null).count());
        response.setRelatedDocuments(relations);
        List<String> contractNos = matchService.splitContractNos(declaration.getContractNo());
        response.setAllocationGroups(buildContractAllocationGroups(contractNos, allocations, relations,
                declarationResp, manualRelations));
        return response;
    }

    private <T> Page<T> funnelPage(CustomsDeclarationPageReqVo req,
                                   java.util.function.BiFunction<CustomsDeclarationPageReqVo, Page<T>, Page<T>> query) {
        normalizePageRequest(req);
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return query.apply(req, new Page<>(safePage(req), safeSize(req)));
    }

    /**
     * 关联单据是一对多关系，分页主查询完成后按当前页批量补齐，避免主查询产生重复分页记录。
     */
    private void enrichRelatedDocuments(List<CustomsDeclarationPageRespVo> records, Long orgId) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> declarationIds = records.stream().map(CustomsDeclarationPageRespVo::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (declarationIds.isEmpty()) {
            return;
        }
        Map<Long, List<CustomsRelatedDocumentRespVo>> relationMap = new HashMap<>();
        relatedDocumentService.listByDeclarationIds(orgId, declarationIds)
                .forEach(item -> relationMap.computeIfAbsent(item.getDeclarationId(), key -> new ArrayList<>()).add(item));
        records.forEach(record -> fillRelatedDocumentFields(record,
                relationMap.getOrDefault(record.getId(), List.of())));
    }

    /**
     * 客户和销售制单人直接来自 AUTO/MANUAL 销售订单关系快照；批量查询当前页，
     * 不依赖匹配明细或发票候选，避免无下游发票的出口订单丢失展示信息。
     */
    private void enrichSalesOrderSnapshots(List<CustomsDeclarationPageRespVo> records, Long orgId) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> declarationIds = records.stream().map(CustomsDeclarationPageRespVo::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (declarationIds.isEmpty()) {
            return;
        }
        Map<Long, List<FmsTaxRefundCustomsSalesOrderRel>> byDeclaration = new HashMap<>();
        salesOrderRelMapper.selectByDeclarationIds(orgId, declarationIds)
                .forEach(relation -> byDeclaration.computeIfAbsent(
                        relation.getCustomsDeclarationId(), key -> new ArrayList<>()).add(relation));
        for (CustomsDeclarationPageRespVo record : records) {
            List<FmsTaxRefundCustomsSalesOrderRel> relations = byDeclaration
                    .getOrDefault(record.getId(), List.of());
            List<CustomsIdNameRespVo> customers = distinctIdNames(relations,
                    FmsTaxRefundCustomsSalesOrderRel::getCustomerId,
                    FmsTaxRefundCustomsSalesOrderRel::getCustomerName);
            List<CustomsIdNameRespVo> preparers = distinctIdNames(relations,
                    FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedBy,
                    FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedName);
            record.setCustomers(customers);
            record.setSalesPreparers(preparers);
            record.setCustomerId(singleId(customers));
            record.setCustomerName(joinNames(customers, record.getCustomerName()));
            record.setSalesPreparedBy(singleId(preparers));
            record.setSalesPreparedName(joinNames(preparers, record.getSalesPreparedName()));
        }
    }

    private void enrichSalesOrderSnapshots(CustomsDeclarationRespVo response,
                                           List<FmsTaxRefundCustomsSalesOrderRel> relations) {
        List<FmsTaxRefundCustomsSalesOrderRel> safeRelations = relations == null ? List.of() : relations;
        List<CustomsIdNameRespVo> customers = distinctIdNames(safeRelations,
                FmsTaxRefundCustomsSalesOrderRel::getCustomerId,
                FmsTaxRefundCustomsSalesOrderRel::getCustomerName);
        List<CustomsIdNameRespVo> preparers = distinctIdNames(safeRelations,
                FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedBy,
                FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedName);
        response.setCustomers(customers);
        response.setSalesPreparers(preparers);
        response.setCustomerId(singleId(customers));
        response.setCustomerName(joinNames(customers, response.getCustomerName()));
        response.setSalesPreparedBy(singleId(preparers));
        response.setSalesPreparedName(joinNames(preparers, response.getSalesPreparedName()));
    }

    private List<CustomsIdNameRespVo> distinctIdNames(
            List<FmsTaxRefundCustomsSalesOrderRel> relations,
            java.util.function.Function<FmsTaxRefundCustomsSalesOrderRel, Long> idGetter,
            java.util.function.Function<FmsTaxRefundCustomsSalesOrderRel, String> nameGetter) {
        Map<String, CustomsIdNameRespVo> values = new LinkedHashMap<>();
        for (FmsTaxRefundCustomsSalesOrderRel relation : relations) {
            Long id = idGetter.apply(relation);
            String name = nameGetter.apply(relation);
            if (id == null && CharSequenceUtil.isBlank(name)) {
                continue;
            }
            String key = id == null ? "name|" + (name == null ? "" : name.trim()) : "id|" + id;
            values.putIfAbsent(key, new CustomsIdNameRespVo(id, name));
        }
        return new ArrayList<>(values.values());
    }

    private Long singleId(List<CustomsIdNameRespVo> values) {
        List<Long> ids = values.stream().map(CustomsIdNameRespVo::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        return ids.size() == 1 ? ids.get(0) : null;
    }

    private String joinNames(List<CustomsIdNameRespVo> values, String fallback) {
        String names = values.stream().map(CustomsIdNameRespVo::getName).filter(CharSequenceUtil::isNotBlank)
                .map(String::trim).distinct().collect(Collectors.joining(","));
        return names.isEmpty() ? fallback : names;
    }

    private void fillRelatedDocumentFields(CustomsDeclarationPageRespVo record,
                                           List<CustomsRelatedDocumentRespVo> relations) {
        record.setSystemCustomsDocuments(toSimpleDocuments(relations, "SYSTEM_CUSTOMS_DOCUMENT"));
        List<CustomsRelatedDocumentSimpleRespVo> outputInvoices =
                toSimpleDocuments(relations, "OUTPUT_INVOICE_STUB");
        List<CustomsRelatedDocumentSimpleRespVo> inputInvoices =
                toSimpleDocuments(relations, "INPUT_INVOICE_STUB");
        // outputInvoices/inputInvoices 是分页接口的标准字段；旧字段保留给已有调用方兼容使用。
        record.setOutputInvoices(outputInvoices);
        record.setInputInvoices(inputInvoices);
        record.setSystemCustomsNo(joinRelationNos(relations, "SYSTEM_CUSTOMS_DOCUMENT", record.getSystemCustomsNo()));
        record.setOutputInvoiceNo(joinRelationNos(relations, "OUTPUT_INVOICE_STUB", record.getOutputInvoiceNo()));
        record.setInputInvoiceNo(joinRelationNos(relations, "INPUT_INVOICE_STUB", record.getInputInvoiceNo()));
    }

    private String joinRelationNos(List<CustomsRelatedDocumentRespVo> relations,
                                   String relationType, String fallback) {
        String joined = relations.stream()
                .filter(item -> relationType.equals(item.getRelationType()))
                .map(CustomsRelatedDocumentRespVo::getRelationNo)
                .filter(CharSequenceUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
        return joined.isEmpty() ? fallback : joined;
    }

    /**
     * 退税申报批次是一对多关系（同一报关单可被多个申报批次申报），
     * 分页主查询完成后按当前页批量补齐，避免主查询产生重复分页记录。
     * 主表 {@code taxRefundBatchNo} 仅展示主批次单值，完整批次以本列表为准。
     */
    private void enrichTaxRefundBatches(List<CustomsDeclarationPageRespVo> records, Long orgId) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> declarationIds = records.stream().map(CustomsDeclarationPageRespVo::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (declarationIds.isEmpty()) {
            return;
        }
        Map<Long, List<CustomsRelatedDocumentRespVo>> batchMap = new HashMap<>();
        declarationBatchService.listByDeclarationIds(orgId, declarationIds)
                .forEach(item -> batchMap.computeIfAbsent(item.getDeclarationId(), key -> new ArrayList<>()).add(item));
        records.forEach(record -> record.setTaxRefundBatches(toSimpleDocuments(
                batchMap.getOrDefault(record.getId(), List.of()), TAX_REFUND_DECLARATION_BATCH)));
    }

    private List<CustomsRelatedDocumentSimpleRespVo> toSimpleDocuments(
            List<CustomsRelatedDocumentRespVo> relations, String relationType) {
        return relations.stream()
                .filter(item -> relationType.equals(item.getRelationType()))
                .filter(item -> item.getRelationId() != null)
                .collect(Collectors.toMap(CustomsRelatedDocumentRespVo::getRelationId,
                        item -> new CustomsRelatedDocumentSimpleRespVo(item.getRelationId(), item.getRelationNo()),
                        (left, right) -> left,
                        java.util.LinkedHashMap::new))
                .values().stream().collect(Collectors.toList());
    }

    private void normalizePageRequest(CustomsDeclarationPageReqVo req) {
        if (req.getDateType() == null) {
            req.setDateType(0);
        }
        if (req.getDateType() == 1) {
            req.setExportDateStart(null);
            req.setExportDateEnd(null);
        } else if (req.getStartDate() == null && req.getExportDateStart() != null) {
            req.setStartDate(req.getExportDateStart());
        }
        if (req.getDateType() == 0 && req.getEndDate() == null && req.getExportDateEnd() != null) {
            req.setEndDate(req.getExportDateEnd());
        }
        if (req.getStartDate() != null) {
            req.setStartDate(DateUtil.beginOfDay(req.getStartDate()));
        }
        if (req.getEndDate() != null) {
            req.setEndDate(DateUtil.beginOfDay(DateUtil.offsetDay(req.getEndDate(), 1)));
        }
        if (req.getSorts() != null) {
            List<SortVO> normalizedSorts = new ArrayList<>();
            for (SortVO sort : req.getSorts()) {
                if (sort == null || (!"exportDate".equals(sort.getSortKey())
                        && !"createTime".equals(sort.getSortKey())
                        && !"goodsAmount".equals(sort.getSortKey()))) {
                    continue;
                }
                SortVO normalized = new SortVO();
                normalized.setSortKey(sort.getSortKey());
                normalized.setSortValue("asc".equalsIgnoreCase(sort.getSortValue()) ? "asc" : "desc");
                normalizedSorts.add(normalized);
            }
            req.setSorts(normalizedSorts);
        }
    }

    /**
     * 电子报关单详情。
     */
    public CustomsDeclarationDetailRespVo detail(CustomsDeclarationDetailReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        FmsTaxRefundCustomsDeclaration declaration = declarationMapper.selectByIdsAndOrg(orgId, List.of(req.getId()))
                .stream().findFirst().orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));
        CustomsDeclarationDetailRespVo result = new CustomsDeclarationDetailRespVo();
        CustomsDeclarationRespVo declarationResp = toDeclarationResp(declaration);
        declarationResp.setRelatedDocuments(relatedDocumentService.listByDeclarationId(orgId, declaration.getId()));
        List<FmsTaxRefundCustomsSalesOrderRel> salesOrderRelations = salesOrderRelMapper.selectByDeclarationId(
                orgId, declaration.getId());
        enrichSalesOrderSnapshots(declarationResp, salesOrderRelations);
        declarationResp.setTaxRefundBatches(toSimpleDocuments(
                declarationBatchService.listByDeclarationIds(orgId, List.of(declaration.getId())),
                TAX_REFUND_DECLARATION_BATCH));
        result.setDeclaration(declarationResp);
        List<FmsTaxRefundCustomsItem> sourceItems = itemMapper.selectByDeclarationId(orgId, declaration.getId());
        result.setItems(sourceItems.stream().map(this::toItemResp).toList());
        // 一次查询报关单全部配单行，再按销售订单、采购订单组装，避免逐商品查询产生 N+1。
        List<CustomsAllocationRowRespVo> allocations = matchDetailMapper.selectByDeclarationId(orgId, declaration.getId());
        List<FmsTaxRefundCustomsSalesOrderRel> manualRelations = salesOrderRelations;
        List<String> contractNos = matchService.splitContractNos(declaration.getContractNo());
        result.setAllocationGroups(buildContractAllocationGroups(contractNos, allocations,
                declarationResp.getRelatedDocuments(), declarationResp, manualRelations));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> rematch(CustomsDeclarationRematchReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<FmsTaxRefundCustomsDeclaration> declarations = declarationMapper.lockByIdsAndOrg(
                user.getTenantId(), user.getOrgId(), req.getIds());
        if (declarations.size() != req.getIds().size()) {
            return BaseResult.ofFail(FmsErrorCode.E70827);
        }
        for (FmsTaxRefundCustomsDeclaration declaration : declarations) {
            if (declaration.getDeclarationStatus() != null && declaration.getDeclarationStatus() > 0) {
                throw new ServiceException(FmsErrorCode.E70830);
            }
            Integer beforeStatus = declaration.getMatchStatus();
            List<FmsTaxRefundCustomsSalesOrderRel> previous =
                    salesOrderRelMapper.selectByDeclarationId(user.getOrgId(), declaration.getId());
            List<FmsTaxRefundCustomsSalesOrderRel> relations =
                    salesOrderRelService.matchAutomatically(declaration, previous, user);
            int status = refreshOrderMatches(declaration, relations, Set.of(), true, user);
            declarationMapper.updateMatchInfo(declaration);
            recordService.writeLog(declaration, "REMATCH", beforeStatus, status, null,
                    req.getRequestNo(), "REMATCH", user);
            // ── 触发点 3（8 类资料同步）：重新匹配改变 5 类链路源头——若该报关单号已在备案库
            // 则逐票重建同步关联附件（未登记票天然 no-op）
            materialTriggerService.syncOnCustomsDeclarationMatched(List.of(declaration.getCustomsNo()));
        }
        return BaseResult.ofSuccess();
    }

    private int refreshOrderMatches(FmsTaxRefundCustomsDeclaration declaration,
                                    List<FmsTaxRefundCustomsSalesOrderRel> relations,
                                    Set<Long> selectedOrderIds, boolean rematch, SecurityUserInfo user) {
        List<Long> orderIds = relations.stream().map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        relatedDocumentService.replaceBySalesOrderIds(declaration, orderIds, user);
        List<FmsTaxRefundCustomsItem> items = itemMapper.selectByDeclarationId(user.getOrgId(), declaration.getId());
        int status = matchService.refresh(declaration, items, relations, selectedOrderIds, rematch, user);
        items.forEach(itemMapper::updateById);
        return status;
    }

    public Page<CustomsSalesOrderGroupRespVo> allocationPage(CustomsAllocationPageReqVo req) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        FmsTaxRefundCustomsDeclaration declaration = declarationMapper.selectByIdsAndOrg(
                        orgId, List.of(req.getCustomsId())).stream().findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));
        if (itemMapper.selectByDeclarationId(orgId, declaration.getId()).stream()
                .noneMatch(item -> item.getId().equals(req.getItemId()))) {
            throw new ServiceException(FmsErrorCode.E70827);
        }
        Page<CustomsSalesOrderGroupRespVo> page = matchDetailMapper.selectSalesOrderGroupPage(
                new Page<>(safePage(req), safeSize(req)), orgId, req.getItemId());
        if (page.getRecords() == null || page.getRecords().isEmpty()) {
            return page;
        }
        List<Long> salesOrderIds = page.getRecords().stream()
                .map(CustomsSalesOrderGroupRespVo::getSalesOrderId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<CustomsAllocationRowRespVo> rows = matchDetailMapper.selectByItemIdAndSalesOrderIds(
                orgId, req.getItemId(), salesOrderIds);
        List<CustomsRelatedDocumentRespVo> relations = relatedDocumentService.listByDeclarationId(
                orgId, declaration.getId());
        List<FmsTaxRefundCustomsSalesOrderRel> salesOrderRelations = salesOrderRelMapper.selectByDeclarationId(
                orgId, declaration.getId());
        CustomsDeclarationRespVo declarationResp = toDeclarationResp(declaration);
        enrichSalesOrderSnapshots(declarationResp, salesOrderRelations);
        List<CustomsSalesOrderGroupRespVo> groups = buildAllocationGroups(rows, relations,
                declarationResp, salesOrderRelations);
        Map<Long, CustomsSalesOrderGroupRespVo> groupMap = groups.stream().collect(Collectors.toMap(
                CustomsSalesOrderGroupRespVo::getSalesOrderId, value -> value,
                (left, right) -> left, LinkedHashMap::new));
        page.setRecords(page.getRecords().stream()
                .map(value -> groupMap.getOrDefault(value.getSalesOrderId(), value))
                .collect(Collectors.toList()));
        return page;
    }

    /**
     * 保存配单明细。
     *
     * <p>入参直接复用电子报关单详情接口返参的 allocationGroups 结构（销售订单 → 采购订单 → 配单行）
     * 以及详情返参的总预计退税金额。配单行按其 customsItemId 归属到报关商品明细后，整体替换当前
     * 报关单的配单关系，未回传的商品行即为清空配单。销售订单、采购订单、进项发票主键仍以
     * 服务端候选快照为准，避免前端伪造单据编号或跨合同配单。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveAllocation(CustomsAllocationSaveReqVo req) {
        if (req.getAllocationGroups() == null || req.getAllocationGroups().isEmpty()) {
            return BaseResult.ofSuccess();
        }
        List<CustomsPurchaseOrderGroupRespVo> allPurchaseOrders =
                req.getAllocationGroups().stream().filter(p -> CollUtil.isNotEmpty(p.getPurchaseOrders()))
                        .flatMap(p -> p.getPurchaseOrders().stream()).toList();
        // 如果全部为空 直接返回
        if (CollUtil.isEmpty(allPurchaseOrders)) {
            return BaseResult.ofSuccess();
        }
        Long customsId = req.getCustomsId();
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsTaxRefundCustomsDeclaration declaration = declarationMapper
                .lockByIdsAndOrg(user.getTenantId(), user.getOrgId(), List.of(customsId)).stream().findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.E70827));
        if (declaration.getDeclarationStatus() != null && declaration.getDeclarationStatus() > 0) {
            throw new ServiceException(FmsErrorCode.E70830);
        }
        List<FmsTaxRefundCustomsItem> items = itemMapper.selectByDeclarationId(user.getOrgId(), declaration.getId());
        if (items.isEmpty()) {
            throw new ServiceException(FmsErrorCode.E70828);
        }
        Map<Long, FmsTaxRefundCustomsItem> itemMap = items.stream().collect(Collectors.toMap(
                FmsTaxRefundCustomsItem::getId, value -> value, (left, right) -> left, LinkedHashMap::new));
        // 配单保存必须沿用当前报关单的 AUTO/MANUAL 销售订单关系；否则手动选择了
        // XML 合同号之外的出口订单时，后续保存会被错误地按原始合同号拒绝。
        List<Long> relationSalesOrderIds = salesOrderRelMapper.selectByDeclarationId(
                        user.getOrgId(), declaration.getId()).stream()
                .map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, List<CustomsAllocationRowRespVo>> rowsByItem = groupAllocationRows(req, itemMap);
        if (rowsByItem.isEmpty()) {
            throw new ServiceException(FmsErrorCode.E70828);
        }

        // 先清理当前报关单的旧配单关系，再按入参重建；任一校验失败都会回滚整个事务，不会留下半成品。
        matchDetailMapper.deleteByDeclarationId(user.getOrgId(), declaration.getId());
        List<FmsTaxRefundCustomsMatchDetail> details = new ArrayList<>();
        for (Map.Entry<Long, List<CustomsAllocationRowRespVo>> entry : rowsByItem.entrySet()) {
            details.addAll(buildItemAllocations(declaration, itemMap.get(entry.getKey()), entry.getValue(),
                    relationSalesOrderIds, user));
        }
        if (!details.isEmpty()) {
            matchDetailMapper.insert(details);
        }

        // 总预计退税金额以人工确认的入参为准落库，未上报时按 0 处理。
        BigDecimal estimatedRefundAmount = req.getEstimatedRefundAmount() == null
                ? BigDecimal.ZERO : req.getEstimatedRefundAmount();
        declarationMapper.updateEstimatedRefundAmount(declaration.getId(), user.getOrgId(), estimatedRefundAmount);

        Integer beforeStatus = declaration.getMatchStatus();
        int afterStatus = refreshDeclarationMatchStatus(declaration, user.getOrgId());
        recordService.writeLog(declaration, "ALLOCATION_SAVE", beforeStatus, afterStatus,
                null, null, "ALLOCATION_SAVE", user);
        return BaseResult.ofSuccess();
    }

    /**
     * 把详情接口结构的配单分组按报关商品明细拍平，供后续按商品行校验和落库。
     */
    private Map<Long, List<CustomsAllocationRowRespVo>> groupAllocationRows(
            CustomsAllocationSaveReqVo req, Map<Long, FmsTaxRefundCustomsItem> itemMap) {
        List<CustomsSalesOrderGroupRespVo> salesGroups =
                req.getAllocationGroups() == null ? List.of() : req.getAllocationGroups();
        Map<Long, List<CustomsAllocationRowRespVo>> rowsByItem = new LinkedHashMap<>();
        for (CustomsSalesOrderGroupRespVo salesGroup : salesGroups) {
            if (salesGroup == null || salesGroup.getPurchaseOrders() == null) {
                continue;
            }
            for (CustomsPurchaseOrderGroupRespVo purchaseGroup : salesGroup.getPurchaseOrders()) {
                if (purchaseGroup == null || purchaseGroup.getAllocations() == null) {
                    continue;
                }
                collectAllocationRows(purchaseGroup.getAllocations(), itemMap, rowsByItem);
            }
        }
        return rowsByItem;
    }

    /**
     * 归集一个采购订单分组下的配单行，按报关商品明细分组。
     *
     * <p>配单行必须归属当前报关单已有的商品行，出现未知 customsItemId 视为前端拼装错误，直接拒绝保存。</p>
     */
    private void collectAllocationRows(List<CustomsAllocationRowRespVo> rows,
                                       Map<Long, FmsTaxRefundCustomsItem> itemMap,
                                       Map<Long, List<CustomsAllocationRowRespVo>> rowsByItem) {
        for (CustomsAllocationRowRespVo row : rows) {
            if (row == null || row.getCustomsItemId() == null || !itemMap.containsKey(row.getCustomsItemId())) {
                throw new ServiceException(FmsErrorCode.E70828);
            }
            rowsByItem.computeIfAbsent(row.getCustomsItemId(), key -> new ArrayList<>()).add(row);
        }
    }

    /**
     * 校验并组装一个报关商品明细下的配单关系。
     *
     * <p>配单数量、配单金额取人工确认值，关联单据主键取服务端候选快照，并回写商品行退税率快照。</p>
     */
    private List<FmsTaxRefundCustomsMatchDetail> buildItemAllocations(
            FmsTaxRefundCustomsDeclaration declaration,
            FmsTaxRefundCustomsItem item,
            List<CustomsAllocationRowRespVo> rows,
            List<Long> relationSalesOrderIds,
            SecurityUserInfo user) {
        BigDecimal itemRate = resolveItemRate(rows);
        BigDecimal totalQuantity = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        Set<Long> inputInvoiceItemIds = new LinkedHashSet<>();
        for (CustomsAllocationRowRespVo row : rows) {
            totalQuantity = totalQuantity.add(row.getAllocatedQuantity());
            totalAmount = totalAmount.add(row.getAllocatedAmount());
            // 同一进项发票明细不允许在一个商品行内重复配单。
            if (row.getInputInvoiceItemId() == null || !inputInvoiceItemIds.add(row.getInputInvoiceItemId())) {
                throw new ServiceException(FmsErrorCode.E70828);
            }
        }
        if (totalQuantity.compareTo(nonNegative(item.getDeclaredQuantity())) > 0
                || totalAmount.compareTo(nonNegative(item.getAmount())) > 0) {
            throw new ServiceException(FmsErrorCode.E70828);
        }

        Map<String, CustomsMatchCandidateRespVo> candidateMap = new LinkedHashMap<>();
        List<Long> candidateSalesOrderIds = relationSalesOrderIds == null
                ? List.of() : relationSalesOrderIds;
        // 库存服务拆分后，库存回溯来源由库存微服务按出口销售订单批量解析
        // （销售订单, 采购入库单）映射传入，候选 SQL 不再直查库存流水表。
        List<String> candidateContractNos = candidateSalesOrderIds.isEmpty()
                ? matchService.splitContractNos(declaration.getContractNo()) : null;
        List<SalesOrderEntryBillRespDto> stockEntrySources = stockEntrySourceResolver.resolve(
                user.getOrgId(), candidateContractNos,
                candidateSalesOrderIds.isEmpty() ? null : candidateSalesOrderIds);
        for (CustomsMatchCandidateRespVo candidate : candidateMapper.findCandidatesByItem(
                user.getOrgId(),
                candidateContractNos,
                candidateSalesOrderIds.isEmpty() ? null : candidateSalesOrderIds,
                trim(item.getProductName()),
                stockEntrySources)) {
            candidateMap.putIfAbsent(candidateKey(candidate), candidate);
        }
        List<CustomsMatchCandidateRespVo> selectedCandidates = new ArrayList<>();
        for (CustomsAllocationRowRespVo row : rows) {
            CustomsMatchCandidateRespVo candidate = candidateMap.get(rowKey(row));
            // 配单数量、金额不能超过来源进项发票明细的可分配上限。
            if (candidate == null
                    || row.getAllocatedQuantity().compareTo(nonNegative(candidate.getInvoiceCount())) > 0
                    || candidate.getInvoiceAmount() != null
                    && row.getAllocatedAmount().compareTo(nonNegative(candidate.getInvoiceAmount())) > 0) {
                throw new ServiceException(FmsErrorCode.E70828);
            }
            selectedCandidates.add(candidate);
        }

        int itemStatus = resolveItemStatus(item, selectedCandidates);
        List<FmsTaxRefundCustomsMatchDetail> details = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            CustomsAllocationRowRespVo row = rows.get(index);
            CustomsMatchCandidateRespVo candidate = selectedCandidates.get(index);
            FmsTaxRefundCustomsMatchDetail entity = new FmsTaxRefundCustomsMatchDetail();
            entity.setTenantId(user.getTenantId());
            entity.setOrgId(user.getOrgId());
            entity.setId(IdWorker.getId());
            entity.setCustomsDeclarationId(declaration.getId());
            entity.setCustomsItemId(item.getId());
            // 关联编号全部使用服务端候选快照，避免客户端篡改单据编号或跨合同配单。
            entity.setSalesOrderId(candidate.getSalesOrderId());
            entity.setSalesOrderNo(candidate.getSalesOrderNo());
            entity.setSalesOrderItemId(candidate.getSalesOrderItemId());
            entity.setPurchaseOrderId(candidate.getPurchaseOrderId());
            entity.setPurchaseOrderNo(candidate.getPurchaseOrderNo());
            entity.setPurchaseOrderItemId(candidate.getPurchaseOrderItemId());
            entity.setInputInvoiceId(candidate.getInputInvoiceId());
            entity.setInputInvoiceNo(candidate.getInputInvoiceNo());
            entity.setInputInvoiceItemId(candidate.getInputInvoiceItemId());
            entity.setMatchSource("MANUAL");
            entity.setMatchStatus(itemStatus);
            entity.setAllocatedQuantity(row.getAllocatedQuantity());
            entity.setAllocatedAmount(row.getAllocatedAmount());
            // 保存用户确认的进项税率快照。详情查询优先读取该快照，避免发票基础数据变化后历史配单回显错误。
            entity.setBaseDataId(row.getBaseDataId());
            entity.setTaxRate(row.getTaxRate());
            entity.setTaxRateCnName(row.getTaxRateCnName());
            entity.setTaxRebateRate(itemRate);
            entity.setEstimatedRefundAmount(row.getAllocatedAmount().multiply(itemRate)
                    .divide(MAX_TAX_REBATE_RATE, 7, RoundingMode.HALF_UP));
            entity.setVersion(0);
            details.add(entity);
        }
        // 人工配单确认的退税率回写商品行快照，供列表展示和后续申报使用。
        itemMapper.updateTaxRebateRate(item.getId(), user.getOrgId(), itemRate);
        return details;
    }

    /**
     * 取商品行的统一退税率：所有配单行数量、金额、退税率必须合法，且退税率必须一致。
     */
    private BigDecimal resolveItemRate(List<CustomsAllocationRowRespVo> rows) {
        BigDecimal itemRate = null;
        for (CustomsAllocationRowRespVo row : rows) {
            BigDecimal rowRate = row.getTaxRebateRate().setScale(1, RoundingMode.HALF_UP);
            if (itemRate == null) {
                itemRate = rowRate;
            } else if (rowRate.compareTo(itemRate) != 0) {
                throw new ServiceException(FmsErrorCode.E70828);
            }
        }
        return itemRate;
    }

    /**
     * 根据所有商品行的当前配单关系和进项发票开票数量重算报关单状态。
     * 开票数量不足报关数量时为部分匹配，不能仅因存在匹配明细就判定全部匹配。
     */
    private int refreshDeclarationMatchStatus(FmsTaxRefundCustomsDeclaration declaration, Long orgId) {
        List<FmsTaxRefundCustomsItem> items = itemMapper.selectByDeclarationId(orgId, declaration.getId());
        Map<Long, BigDecimal> invoiceQuantityMap = matchDetailMapper
                .selectMatchedQuantityByDeclarationId(orgId, declaration.getId()).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(CustomsItemMatchQuantityRespVo::getCustomsItemId,
                        value -> value.getInvoiceQuantity() == null
                                ? BigDecimal.ZERO : value.getInvoiceQuantity(),
                        BigDecimal::add));
        int matched = 0;
        int complete = 0;
        for (FmsTaxRefundCustomsItem item : items) {
            BigDecimal invoiceQuantity = invoiceQuantityMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (invoiceQuantity.signum() <= 0) {
                continue;
            }
            matched++;
            BigDecimal declaredQuantity = item.getDeclaredQuantity() == null
                    ? BigDecimal.ZERO : item.getDeclaredQuantity();
            if (invoiceQuantity.compareTo(declaredQuantity) >= 0) {
                complete++;
            }
        }
        int status = !items.isEmpty() && complete == items.size()
                ? CustomsMatchStatusEnum.COMPLETE.getValue()
                : matched > 0 ? CustomsMatchStatusEnum.PARTIAL.getValue()
                : CustomsMatchStatusEnum.UNMATCHED.getValue();
        declaration.setMatchStatus(status);
        declarationMapper.updateMatchStatus(declaration.getId(), orgId, status);
        declaration.setMatchStatus(status);
        return status;
    }

    /** 匹配明细按 XML 合同协议号展示，历史记录没有空关系时同样补齐空卡。 */
    private List<CustomsSalesOrderGroupRespVo> buildContractAllocationGroups(
            List<String> contractNos,
            List<CustomsAllocationRowRespVo> rows,
            List<CustomsRelatedDocumentRespVo> relations,
            CustomsDeclarationRespVo declaration,
            List<FmsTaxRefundCustomsSalesOrderRel> salesOrderRelations) {
        List<CustomsSalesOrderGroupRespVo> groups = buildAllocationGroups(rows, relations, declaration, salesOrderRelations);
        if (contractNos.isEmpty()) {
            return groups;
        }
        Map<String, Integer> contractOrder = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> representedContracts = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        groups.stream().map(CustomsSalesOrderGroupRespVo::getSourceContractNo)
                .filter(CharSequenceUtil::isNotBlank).map(String::trim).forEach(representedContracts::add);
        for (String contractNo : contractNos) {
            contractOrder.putIfAbsent(contractNo, contractOrder.size());
            if (representedContracts.add(contractNo)) {
                CustomsSalesOrderGroupRespVo placeholder = new CustomsSalesOrderGroupRespVo();
                placeholder.setSourceContractNo(contractNo);
                placeholder.setPurchaseOrders(List.of());
                placeholder.setOutputInvoices(List.of());
                placeholder.setEstimatedRefundAmount(BigDecimal.ZERO);
                groups.add(placeholder);
            }
        }
        groups.sort(Comparator.comparingInt(group -> contractOrder.getOrDefault(
                CharSequenceUtil.nullToEmpty(group.getSourceContractNo()).trim(), Integer.MAX_VALUE)));
        return groups;
    }

    /**
     * 将兼容的平铺配单关系组装成销售订单 -> 采购订单嵌套结构。
     * 数据先一次查出，再在内存分组，避免按销售订单或采购订单循环查询产生 N+1。
     */
    private List<CustomsSalesOrderGroupRespVo> buildAllocationGroups(
            List<CustomsAllocationRowRespVo> rows,
            List<CustomsRelatedDocumentRespVo> relations,
            CustomsDeclarationRespVo declaration,
            List<FmsTaxRefundCustomsSalesOrderRel> salesOrderRelations) {
        Map<Long, CustomsSalesOrderGroupRespVo> salesGroups = new LinkedHashMap<>();
        Map<Long, Map<Long, CustomsPurchaseOrderGroupRespVo>> purchaseGroups = new HashMap<>();
        Map<Long, FmsTaxRefundCustomsSalesOrderRel> salesOrderRelationMap = new LinkedHashMap<>();
        // AUTO 和 MANUAL 关系都是分组种子。即使没有采购订单/发票候选，
        // 也必须保留出口订单及其客户、销售制单人快照。
        if (salesOrderRelations != null) {
            for (FmsTaxRefundCustomsSalesOrderRel relation : salesOrderRelations) {
                if (relation == null || relation.getSalesOrderId() == null) {
                    continue;
                }
                salesOrderRelationMap.putIfAbsent(relation.getSalesOrderId(), relation);
                CustomsSalesOrderGroupRespVo group = newSalesOrderGroup(
                        relation.getSalesOrderId(), relation.getSalesOrderNo(),
                        relation.getSourceContractNo(), relations, declaration, relation, null);
                salesGroups.putIfAbsent(relation.getSalesOrderId(), group);
                purchaseGroups.putIfAbsent(relation.getSalesOrderId(), new LinkedHashMap<>());
            }
        }
        if (rows == null) {
            return new ArrayList<>(salesGroups.values());
        }
        for (CustomsAllocationRowRespVo row : rows) {
            if (row == null || row.getSalesOrderId() == null || row.getPurchaseOrderId() == null) {
                continue;
            }
            CustomsSalesOrderGroupRespVo salesGroup = salesGroups.computeIfAbsent(row.getSalesOrderId(), key -> newSalesOrderGroup(row.getSalesOrderId(), row.getSalesOrderNo(),
                    row.getSourceContractNo(), relations, declaration,
                    salesOrderRelationMap.get(row.getSalesOrderId()), row));
            if (salesGroup.getOutputInvoices() == null) {
                salesGroup.setOutputInvoices(toSimpleDocumentsForSalesOrder(relations, "OUTPUT_INVOICE_STUB",
                        row.getSalesOrderId()));
            }
            Map<Long, CustomsPurchaseOrderGroupRespVo> purchaseById = purchaseGroups
                    .computeIfAbsent(row.getSalesOrderId(), key -> new LinkedHashMap<>());
            CustomsPurchaseOrderGroupRespVo purchaseGroup = purchaseById.computeIfAbsent(row.getPurchaseOrderId(), key -> {
                CustomsPurchaseOrderGroupRespVo value = new CustomsPurchaseOrderGroupRespVo();
                value.setPurchaseOrderId(row.getPurchaseOrderId());
                value.setPurchaseOrderNo(row.getPurchaseOrderNo());
                value.setSupplierId(row.getSupplierId());
                value.setSupplierName(row.getSupplierName());
                value.setInputInvoices(new ArrayList<>());
                value.setAllocations(new ArrayList<>());
                value.setEstimatedRefundAmount(BigDecimal.ZERO);
                salesGroup.getPurchaseOrders().add(value);
                return value;
            });
            purchaseGroup.getAllocations().add(row);
            addInputInvoice(purchaseGroup, row.getInputInvoice());
            BigDecimal refund = row.getEstimatedRefundAmount() == null
                    ? BigDecimal.ZERO : row.getEstimatedRefundAmount();
            purchaseGroup.setEstimatedRefundAmount(purchaseGroup.getEstimatedRefundAmount().add(refund));
            salesGroup.setEstimatedRefundAmount(salesGroup.getEstimatedRefundAmount().add(refund));
        }
        return new ArrayList<>(salesGroups.values());
    }

    private CustomsSalesOrderGroupRespVo newSalesOrderGroup(Long salesOrderId,
                                                            String salesOrderNo,
                                                            String sourceContractNo,
                                                            List<CustomsRelatedDocumentRespVo> relations,
                                                            CustomsDeclarationRespVo declaration,
                                                            FmsTaxRefundCustomsSalesOrderRel relationSnapshot,
                                                            CustomsAllocationRowRespVo row) {
        CustomsSalesOrderGroupRespVo value = new CustomsSalesOrderGroupRespVo();
        value.setSalesOrderId(salesOrderId);
        value.setSalesOrderNo(salesOrderNo);
        String relationContractNo = relationSnapshot == null ? null : relationSnapshot.getSourceContractNo();
        value.setSourceContractNo(CharSequenceUtil.isNotBlank(relationContractNo)
                ? relationContractNo : sourceContractNo);
        // 关系表销售订单快照优先；只有历史缺失关系时才兼容候选/主表快照。
        value.setCustomerId(firstNonNull(
                relationSnapshot == null ? null : relationSnapshot.getCustomerId(),
                row == null ? null : row.getCustomerId(), declaration == null ? null : declaration.getCustomerId()));
        value.setCustomerName(firstNonBlank(
                relationSnapshot == null ? null : relationSnapshot.getCustomerName(),
                row == null ? null : row.getCustomerName(), declaration == null ? null : declaration.getCustomerName()));
        value.setSalesPreparedBy(firstNonNull(
                relationSnapshot == null ? null : relationSnapshot.getSalesPreparedBy(),
                row == null ? null : row.getSalesPreparedBy(), declaration == null ? null : declaration.getSalesPreparedBy()));
        value.setSalesPreparedName(firstNonBlank(
                relationSnapshot == null ? null : relationSnapshot.getSalesPreparedName(),
                row == null ? null : row.getSalesPreparedName(), declaration == null ? null : declaration.getSalesPreparedName()));
        value.setOutputInvoices(toSimpleDocumentsForSalesOrder(relations, "OUTPUT_INVOICE_STUB", salesOrderId));
        value.setPurchaseOrders(new ArrayList<>());
        value.setEstimatedRefundAmount(BigDecimal.ZERO);
        return value;
    }

    @SafeVarargs
    private final <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (CharSequenceUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private void addInputInvoice(CustomsPurchaseOrderGroupRespVo group,
                                 CustomsRelatedDocumentSimpleRespVo invoice) {
        if (invoice == null || invoice.getId() == null) {
            return;
        }
        boolean exists = group.getInputInvoices().stream()
                .anyMatch(value -> same(value.getId(), invoice.getId()));
        if (!exists) {
            group.getInputInvoices().add(invoice);
        }
    }

    private List<CustomsRelatedDocumentSimpleRespVo> toSimpleDocumentsForSalesOrder(
            List<CustomsRelatedDocumentRespVo> relations, String relationType, Long salesOrderId) {
        if (relations == null) {
            return List.of();
        }
        return relations.stream()
                .filter(item -> relationType.equals(item.getRelationType()))
                .filter(item -> same(item.getSourceSalesOrderId(), salesOrderId))
                .filter(item -> item.getRelationId() != null)
                .collect(Collectors.toMap(CustomsRelatedDocumentRespVo::getRelationId,
                        item -> new CustomsRelatedDocumentSimpleRespVo(item.getRelationId(), item.getRelationNo()),
                        (left, right) -> left, LinkedHashMap::new))
                .values().stream().collect(Collectors.toList());
    }

    private String candidateKey(CustomsMatchCandidateRespVo candidate) {
        return String.valueOf(candidate.getSalesOrderId()) + ':' + candidate.getPurchaseOrderId() + ':'
                + candidate.getInputInvoiceId() + ':' + candidate.getInputInvoiceItemId();
    }

    /**
     * 配单行定位键：入参和候选使用同一套业务主键，保存时以候选快照为准。
     */
    private String rowKey(CustomsAllocationRowRespVo row) {
        return String.valueOf(row.getSalesOrderId()) + ':' + row.getPurchaseOrderId() + ':'
                + row.getInputInvoiceId() + ':' + row.getInputInvoiceItemId();
    }

    /**
     * 配单保存后的商品状态按所选进项发票明细开票数量汇总判断。
     * 数量为 0 为未匹配，小于报关数量为部分匹配，达到或超过报关数量为全部匹配。
     */
    private int resolveItemStatus(FmsTaxRefundCustomsItem item,
                                  List<CustomsMatchCandidateRespVo> candidates) {
        BigDecimal invoiceQuantity = candidates == null ? BigDecimal.ZERO : candidates.stream()
                .map(CustomsMatchCandidateRespVo::getInvoiceCount)
                .map(this::nonNegative)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (invoiceQuantity.signum() <= 0) {
            return CustomsMatchStatusEnum.UNMATCHED.getValue();
        }
        BigDecimal declaredQuantity = nonNegative(item == null ? null : item.getDeclaredQuantity());
        return invoiceQuantity.compareTo(declaredQuantity) < 0
                ? CustomsMatchStatusEnum.PARTIAL.getValue()
                : CustomsMatchStatusEnum.COMPLETE.getValue();
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private CustomsDeclarationRespVo toDeclarationResp(FmsTaxRefundCustomsDeclaration source) {
        CustomsDeclarationRespVo result = new CustomsDeclarationRespVo();
        result.setId(source.getId());
        result.setCustomsNo(source.getCustomsNo());
        result.setExportDate(source.getExportDate());
        result.setContractNo(source.getContractNo());
        result.setTradeType(source.getTradeType());
        // tradeMode 返回当前语言名称（前端列表/详情直接展示），原始代码保留在 tradeModeCode
        String tradeModeCode = source.getTradeMode();
        result.setTradeModeCode(tradeModeCode);
        result.setTradeMode(tradeModeName(customsTradeI18nMap(), tradeModeCode));
        result.setTransportName(source.getTransportName());
        result.setInspectionNo(source.getInspectionNo());
        result.setVerificationNo(source.getVerificationNo());
        result.setFreightAmount(source.getFreightAmount());
        result.setFreightType(source.getFreightType());
        result.setFreightCurrency(source.getFreightCurrency());
        result.setFreightSummary(source.getFreightAmount());
        result.setInsuranceAmount(source.getInsuranceAmount());
        result.setInsuranceType(source.getInsuranceType());
        result.setInsuranceCurrency(source.getInsuranceCurrency());
        result.setInsuranceSummary(source.getInsuranceAmount());
        result.setOtherFeeAmount(source.getOtherFeeAmount());
        result.setOtherFeeType(source.getOtherFeeType());
        result.setOtherFeeCurrency(source.getOtherFeeCurrency());
        result.setOtherSummary(source.getOtherFeeAmount());
        result.setGoodsAmount(source.getGoodsAmount());
        result.setEstimatedRefundAmount(source.getEstimatedRefundAmount());
        result.setMatchStatus(source.getMatchStatus());
        result.setCustomerId(source.getCustomerId());
        result.setCustomerName(source.getCustomerName());
        result.setSalesPreparedName(source.getSalesPreparedName());
        result.setSalesPreparedBy(source.getSalesPreparedBy());
        result.setFormInvoiceNo(source.getFormInvoiceNo());
        result.setSystemCustomsNo(source.getSystemCustomsNo());
        result.setOutputInvoiceNo(source.getOutputInvoiceNo());
        result.setInputInvoiceNo(source.getInputInvoiceNo());
        result.setRemark(source.getRemark());
        result.setDeclarationStatus(source.getDeclarationStatus());
        result.setTaxRefundBatchNo(source.getTaxRefundBatchNo());
        result.setImportTaskId(source.getImportTaskId());
        result.setSourceFileId(source.getSourceFileId());
        result.setSourceFileName(source.getSourceFileName());
        result.setSourceFileHash(source.getSourceFileHash());
        result.setVersion(source.getVersion());
        result.setCreateTime(source.getCreateTime());
        return result;
    }

    /**
     * 报关商品明细转返参；计量单位名称按当前语言环境做国际化。
     */
    private CustomsItemRespVo toItemResp(FmsTaxRefundCustomsItem source) {
        Map<String, String> unitMap = customsUnitI18nMap();
        CustomsItemRespVo result = new CustomsItemRespVo();
        result.setId(source.getId());
        result.setCustomsDeclarationId(source.getCustomsDeclarationId());
        result.setItemNo(source.getItemNo());
        result.setHsCode(source.getHsCode());
        result.setProductName(source.getProductName());
        result.setCurrency(source.getCurrency());
        result.setAmount(source.getAmount());
        result.setDeclaredQuantity(source.getDeclaredQuantity());
        result.setDeclaredUnit(unitName(unitMap, source.getDeclaredUnit()));
        result.setFirstQuantity(source.getFirstQuantity());
        result.setFirstUnit(unitName(unitMap, source.getFirstUnit()));
        result.setSecondQuantity(source.getSecondQuantity());
        result.setSecondUnit(unitName(unitMap, source.getSecondUnit()));
        result.setUnitPrice(DecimalFormatUtil.settingAmountFormat(source.getUnitPrice()));
        result.setTaxRebateRate(source.getTaxRebateRate());
        result.setVersion(source.getVersion());
        return result;
    }

    private long safePage(PageVO req) {
        return req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
    }

    private long safeSize(PageVO req) {
        return req.getPageSize() == null ? 20 : Math.min(Math.max(req.getPageSize(), 1), 100);
    }

    private long manualSafePage(CustomsManualSalesOrderPageReqVo req) {
        return req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
    }

    private long manualSafeSize(CustomsManualSalesOrderPageReqVo req) {
        return req.getPageSize() == null ? 20 : Math.min(Math.max(req.getPageSize(), 1), 100);
    }

    private boolean same(Long left, Long right) {
        return left == null ? right == null : left.equals(right);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    /* ===================== 海关参数国际化 ===================== */

    /**
     * 监管方式字典（customs_trade）按当前语言环境翻译：code → 名称。
     * 字典数据由 customs_trade_dict.sql 落库，英文名在 i18n/dict_en.json。
     * 海关字典的入库归一与通用翻译能力已收敛至 {@link com.huake.erp.fms.service.FmsCustomsDictService}
     * （货物报关单/电子报关单共用,业务模块不再互相依赖）。
     */
    private Map<String, String> customsTradeI18nMap() {
        return dictTypeService.dictDataI18nKeyMap(DictDataEnum.CUSTOMS_TRADE.getDictType(), currentLocale());
    }

    /**
     * 计量单位字典（customs_unit）按当前语言环境翻译：海关单位代码 → 当前语言名称。
     * 报关单里存的是海关计量单位代码（如 035），不是名称，所以必须按 dict_value 取名称再翻译；
     * 不能使用按 dict_label 互译的 dictDataI18nValueMap，否则代码无法命中映射，会原样返回 035。
     */
    private Map<String, String> customsUnitI18nMap() {
        return dictTypeService.dictDataI18nValueLabelMap(DictDataEnum.CUSTOMS_UNIT.getDictType(), currentLocale());
    }

    private Locale currentLocale() {
        return UserLocaleContextHolder.getLocale();
    }

    /**
     * 监管方式代码 → 当前语言名称。字典尚未落库或缺项时原样返回，保证接口不会因为国际化变空。
     */
    private String tradeModeName(Map<String, String> tradeModeMap, String tradeMode) {
        if (CharSequenceUtil.isBlank(tradeMode)) {
            return tradeMode;
        }
        String code = tradeMode.trim();
        return tradeModeMap.getOrDefault(code, code);
    }

    /**
     * 计量单位名称 → 当前语言名称。字典缺项时原样返回。
     */
    private String unitName(Map<String, String> unitMap, String unit) {
        if (CharSequenceUtil.isBlank(unit)) {
            return unit;
        }
        String name = unit.trim();
        return unitMap.getOrDefault(name, name);
    }

}
