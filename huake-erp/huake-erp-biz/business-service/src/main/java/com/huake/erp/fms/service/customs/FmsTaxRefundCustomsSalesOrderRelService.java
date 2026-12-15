package com.huake.erp.fms.service.customs;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.customs.vo.req.CustomsManualMatchSaveReqVo;
import com.huake.erp.fms.customs.vo.resp.CustomsManualSalesOrderRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsSalesOrderRelMapper;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 电子报关单与出口销售订单关系服务。
 *
 * <p>关系表是客户、销售制单人和系统报关单证展示的入口。自动匹配和人工匹配
 * 只在关系来源及订单查询入口上有差异，均保存服务端销售订单快照和未匹配的 XML 合同协议号。</p>
 */
@Service
public class FmsTaxRefundCustomsSalesOrderRelService {

    @Resource
    private FmsTaxRefundCustomsSalesOrderRelMapper mapper;

    @Resource
    private FmsTaxRefundCustomsMatchService matchService;

    public List<FmsTaxRefundCustomsSalesOrderRel> matchAutomatically(
            FmsTaxRefundCustomsDeclaration declaration,
            List<FmsTaxRefundCustomsSalesOrderRel> current,
            SecurityUserInfo user) {
        List<String> contractNos = matchService.splitContractNos(declaration.getContractNo());
        Map<String, FmsTaxRefundCustomsSalesOrderRel> existingByContract = indexByContract(current);
        List<FmsTaxRefundCustomsSalesOrderRel> manual = current.stream()
                .filter(relation -> relation.getSalesOrderId() != null && "MANUAL".equals(relation.getSourceType()))
                .collect(Collectors.toList());
        Map<String, FmsTaxRefundCustomsSalesOrderRel> manualByContract = indexByContract(manual);
        Set<Long> usedOrders = manual.stream().map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                .collect(Collectors.toCollection(HashSet::new));
        List<String> autoContracts = contractNos.stream().filter(no -> !manualByContract.containsKey(no))
                .collect(Collectors.toList());
        Map<String, CustomsManualSalesOrderRespVo> autoOrders = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (!autoContracts.isEmpty()) {
            for (CustomsManualSalesOrderRespVo order : mapper.selectSalesOrdersByContractNos(
                    user.getOrgId(), autoContracts)) {
                if (!usedOrders.contains(order.getId())) {
                    autoOrders.putIfAbsent(order.getNo(), order);
                }
            }
        }
        List<FmsTaxRefundCustomsSalesOrderRel> replacements = new ArrayList<>();
        for (int i = 0; i < contractNos.size(); i++) {
            String contractNo = contractNos.get(i);
            if (!manualByContract.containsKey(contractNo)) {
                replacements.add(newRelation(declaration, contractNo, autoOrders.get(contractNo), "AUTO",
                        existingByContract.get(contractNo), user, i + 1));
            }
        }
        Set<Long> manualIds = manual.stream().map(FmsTaxRefundCustomsSalesOrderRel::getId).collect(Collectors.toSet());
        List<Long> replacedIds = current.stream().map(FmsTaxRefundCustomsSalesOrderRel::getId)
                .filter(id -> !manualIds.contains(id)).collect(Collectors.toList());
        return saveRelations(declaration, manual, replacements, replacedIds, user);
    }

    public List<FmsTaxRefundCustomsSalesOrderRel> matchManually(
            FmsTaxRefundCustomsDeclaration declaration,
            List<FmsTaxRefundCustomsSalesOrderRel> current,
            CustomsManualMatchSaveReqVo req,
            SecurityUserInfo user) {
        List<String> contractNos = matchService.splitContractNos(declaration.getContractNo());
        Set<String> xmlContracts = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        xmlContracts.addAll(contractNos);
        Map<String, Long> selections = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Set<Long> selectedIds = new LinkedHashSet<>();
        for (CustomsManualMatchSaveReqVo.SalesOrder selection : req.getSalesOrders()) {
            String contractNo = selection.getSourceContractNo().trim();
            if (!xmlContracts.contains(contractNo)
                    || selections.putIfAbsent(contractNo, selection.getSaleOrderId()) != null) {
                throw new ServiceException(FmsErrorCode.E70838);
            }
            if (!selectedIds.add(selection.getSaleOrderId())) {
                throw new ServiceException(FmsErrorCode.E70839);
            }
        }
        Map<Long, CustomsManualSalesOrderRespVo> orders = mapper.selectSalesOrdersByIds(
                        req, user.getOrgId(), new ArrayList<>(selectedIds)).stream()
                .collect(Collectors.toMap(CustomsManualSalesOrderRespVo::getId, value -> value));
        if (!orders.keySet().containsAll(selectedIds)) {
            throw new ServiceException(FmsErrorCode.E70827);
        }

        List<FmsTaxRefundCustomsSalesOrderRel> retained = new ArrayList<>();
        List<Long> replacedIds = new ArrayList<>();
        for (FmsTaxRefundCustomsSalesOrderRel relation : current) {
            String contractNo = relation.getSourceContractNo() == null ? "" : relation.getSourceContractNo().trim();
            if (selections.containsKey(contractNo)) {
                replacedIds.add(relation.getId());
            } else if (selectedIds.contains(relation.getSalesOrderId())) {
                if (xmlContracts.contains(contractNo)) {
                    throw new ServiceException(FmsErrorCode.E70839);
                }
                // 旧版人工匹配把订单号当作合同号。用户明确选定 XML 卡片后可归位该订单。
                replacedIds.add(relation.getId());
            } else {
                retained.add(relation);
            }
        }
        Map<String, FmsTaxRefundCustomsSalesOrderRel> existingByContract = indexByContract(current);
        List<FmsTaxRefundCustomsSalesOrderRel> replacements = new ArrayList<>();
        for (int i = 0; i < contractNos.size(); i++) {
            String contractNo = contractNos.get(i);
            Long salesOrderId = selections.get(contractNo);
            if (salesOrderId != null) {
                replacements.add(newRelation(declaration, contractNo, orders.get(salesOrderId), "MANUAL",
                        existingByContract.get(contractNo), user, i + 1));
            } else if (!existingByContract.containsKey(contractNo)) {
                replacements.add(newRelation(declaration, contractNo, null, "AUTO", null, user, i + 1));
            }
        }
        return saveRelations(declaration, retained, replacements, replacedIds, user);
    }

    private Map<String, FmsTaxRefundCustomsSalesOrderRel> indexByContract(
            List<FmsTaxRefundCustomsSalesOrderRel> relations) {
        Map<String, FmsTaxRefundCustomsSalesOrderRel> byContract = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (FmsTaxRefundCustomsSalesOrderRel relation : relations) {
            if (relation.getSourceContractNo() != null) {
                byContract.putIfAbsent(relation.getSourceContractNo().trim(), relation);
            }
        }
        return byContract;
    }

    private List<FmsTaxRefundCustomsSalesOrderRel> saveRelations(
            FmsTaxRefundCustomsDeclaration declaration, List<FmsTaxRefundCustomsSalesOrderRel> retained,
            List<FmsTaxRefundCustomsSalesOrderRel> replacements, List<Long> replacedIds, SecurityUserInfo user) {
        if (!replacedIds.isEmpty()) {
            mapper.deleteByRelationIds(user.getOrgId(), declaration.getId(), replacedIds);
        }
        if (!replacements.isEmpty()) {
            mapper.batchInsert(replacements);
        }
        List<FmsTaxRefundCustomsSalesOrderRel> relations = new ArrayList<>(retained);
        relations.addAll(replacements);
        relations.sort(Comparator.comparing(FmsTaxRefundCustomsSalesOrderRel::getSortNo)
                .thenComparing(FmsTaxRefundCustomsSalesOrderRel::getId));
        applyDeclarationSnapshot(declaration, relations);
        return relations;
    }

    private FmsTaxRefundCustomsSalesOrderRel newRelation(
            FmsTaxRefundCustomsDeclaration declaration, String contractNo, CustomsManualSalesOrderRespVo order,
            String sourceType, FmsTaxRefundCustomsSalesOrderRel existing, SecurityUserInfo user, int sortNo) {
        FmsTaxRefundCustomsSalesOrderRel relation = new FmsTaxRefundCustomsSalesOrderRel();
        relation.setId(existing == null ? IdWorker.getId() : existing.getId());
        relation.setTenantId(user.getTenantId());
        relation.setOrgId(user.getOrgId());
        relation.setCustomsDeclarationId(declaration.getId());
        relation.setSortNo(sortNo);
        relation.setSourceContractNo(contractNo);
        relation.setSourceType(sourceType);
        relation.setDeleteFlag(0);
        relation.setCreateBy(existing == null ? user.getUserId() : existing.getCreateBy());
        Date now = new Date();
        relation.setCreateTime(existing == null ? now : existing.getCreateTime());
        relation.setUpdateBy(user.getUserId());
        relation.setUpdateTime(now);
        if (order != null) {
            relation.setSalesOrderId(order.getId());
            relation.setSalesOrderNo(order.getNo());
            relation.setCustomerId(order.getCustomerId());
            relation.setCustomerName(order.getCustomerName());
            relation.setSalesPreparedBy(order.getSalesPreparedBy());
            relation.setSalesPreparedName(order.getSalesPreparedName());
        }
        return relation;
    }

    private void applyDeclarationSnapshot(FmsTaxRefundCustomsDeclaration declaration,
                                          List<FmsTaxRefundCustomsSalesOrderRel> relations) {
        List<FmsTaxRefundCustomsSalesOrderRel> valid = relations == null ? List.of() : relations;
        List<Long> customerIds = valid.stream().map(FmsTaxRefundCustomsSalesOrderRel::getCustomerId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> preparerIds = valid.stream().map(FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedBy)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        declaration.setCustomerId(customerIds.size() == 1 ? customerIds.get(0) : null);
        declaration.setSalesPreparedBy(preparerIds.size() == 1 ? preparerIds.get(0) : null);
        declaration.setCustomerName(joinDistinct(valid.stream()
                .map(FmsTaxRefundCustomsSalesOrderRel::getCustomerName).collect(Collectors.toList())));
        declaration.setSalesPreparedName(joinDistinct(valid.stream()
                .map(FmsTaxRefundCustomsSalesOrderRel::getSalesPreparedName).collect(Collectors.toList())));
    }

    private String joinDistinct(List<String> values) {
        return values.stream().filter(Objects::nonNull).map(String::trim).filter(value -> !value.isEmpty())
                .distinct().collect(Collectors.joining(","));
    }

}
