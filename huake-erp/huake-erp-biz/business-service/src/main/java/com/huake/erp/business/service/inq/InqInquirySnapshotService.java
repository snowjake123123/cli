package com.huake.erp.business.service.inq;

import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 持锁业务的批量资料装载与安全物理清理。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquirySnapshotService {

    private final InqInquiryDataMapper dataMapper;
    private final SysFileService sysFileService;

    /**
     * 批量读取并以实际对象类型裁剪文件，防止不同业务相同数字 ID 误删。
     *
     * @param ids     已锁采购单
     * @param saleIds 已锁关联销售单，可空集合
     * @return 当前态
     */
    public InqInquirySnapshot load(Collection<Long> ids, Collection<Long> saleIds) {
        InqInquirySnapshot snapshot = new InqInquirySnapshot();
        dataMapper.products(ids, saleIds).forEach(row -> snapshot.getProducts().put(row.getInquiryProductId(), row));
        if (!ids.isEmpty()) {
            dataMapper.quotations(ids).forEach(row -> snapshot.getQuotations().put(row.getId(), row));
            dataMapper.recommendations(ids).forEach(row -> snapshot.getRecommendations().put(row.getId(), row));
        }
        if (!saleIds.isEmpty()) {
            snapshot.setDemands(dataMapper.demands(saleIds));
        }
        if (!snapshot.getQuotations().isEmpty() || !saleIds.isEmpty()) {
            snapshot.setRelations(dataMapper.relations(snapshot.getQuotations().keySet(), saleIds));
            snapshot.setAdoptedQuotationIds(snapshot.getRelations().stream()
                    .map(InqSaleInquiryRelation::getInquiryProductQuotationId).distinct().toList());
        }
        Set<Long> objectIds = new HashSet<>(ids);
        objectIds.addAll(saleIds);
        objectIds.addAll(snapshot.getProducts().keySet());
        objectIds.addAll(snapshot.getRecommendations().keySet());
        objectIds.addAll(snapshot.getQuotations().keySet());
        for (SysFileRelated row : dataMapper.files(objectIds)) {
            if (matchesFile(snapshot, row, ids, saleIds)) {
                snapshot.getFiles().put(row.getRelatedId(), row);
            }
        }
        log.debug("批量读取询价当前态，heads={}，products={}，quotations={}", ids.size(),
                snapshot.getProducts().size(), snapshot.getQuotations().size());
        return snapshot;
    }

    /**
     * 清理已锁手动新增单，只删本业务关联，不删除主文件、共享档案及操作流水。
     *
     * @param ids      通过权限校验的采购询价单
     * @param snapshot 相应当前态
     */
    public void removeManualInquiryData(Collection<Long> ids, InqInquirySnapshot snapshot) {
        if (!snapshot.getFiles().isEmpty()) {
            deleteFileRelations(snapshot.getFiles().values());
        }
        if (!snapshot.getQuotations().isEmpty()) {
            dataMapper.deleteQuotations(snapshot.getQuotations().keySet());
        }
        if (!snapshot.getRecommendations().isEmpty()) {
            dataMapper.deleteRecommendations(snapshot.getRecommendations().keySet());
        }
        if (!snapshot.getProducts().isEmpty()) {
            dataMapper.deleteProducts(snapshot.getProducts().keySet());
        }
        dataMapper.deletePersonalHeads(ids);
    }

    /**
     * 通过文件模块既有接口按对象类型、对象主键删除已核验的附件关联。
     *
     * @param files 已按询价业务对象过滤的附件关联
     */
    void deleteFileRelations(Collection<SysFileRelated> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        Map<String, BizFileReq> requests = files.stream().collect(Collectors.toMap(
                row -> row.getObjType() + ":" + row.getObjId(),
                row -> new BizFileReq().withObjType(row.getObjType()).withObjId(row.getObjId())
                        .withDeleteRelatedIdList(new ArrayList<>(List.of(row.getRelatedId()))),
                (first, second) -> {
                    first.getDeleteIdList().addAll(second.getDeleteIdList());
                    return first;
                }));
        sysFileService.updateFileRelated(new ArrayList<>(requests.values()));
    }

    /**
     * 从双单快照裁出待删除源单，避免把目标数据送入源单清理。
     *
     * @param all       双单快照
     * @param inquiryId 手动新增单
     * @return 只包含源数据的清理集合
     */
    public InqInquirySnapshot manualInquirySubset(InqInquirySnapshot all, Long inquiryId) {
        return manualInquirySubset(all, List.of(inquiryId));
    }

    /**
     * 从批量快照中裁出多张待删除手动新增单，避免把保留单数据送入清理。
     *
     * @param all        全部来源单及保留单快照
     * @param inquiryIds 待删除手动新增单
     * @return 只包含来源数据的清理集合
     */
    public InqInquirySnapshot manualInquirySubset(InqInquirySnapshot all, Collection<Long> inquiryIds) {
        InqInquirySnapshot subset = new InqInquirySnapshot();
        all.getProducts().values().stream().filter(row -> containsId(inquiryIds, row.getPurInquiryId()))
                .forEach(row -> subset.getProducts().put(row.getInquiryProductId(), row));
        all.getQuotations().values().stream().filter(row -> containsId(inquiryIds, row.getInquiryId()))
                .forEach(row -> subset.getQuotations().put(row.getId(), row));
        all.getRecommendations().values().stream().filter(row -> containsId(inquiryIds, row.getInquiryId()))
                .forEach(row -> subset.getRecommendations().put(row.getId(), row));
        all.getFiles().values().stream().filter(row -> matchesFile(subset, row, inquiryIds, List.of()))
                .forEach(row -> subset.getFiles().put(row.getRelatedId(), row));
        return subset;
    }

    private boolean containsId(Collection<Long> ids, Long id) {
        return id != null && ids.contains(id);
    }

    private boolean matchesFile(InqInquirySnapshot snapshot, SysFileRelated row, Collection<Long> ids, Collection<Long> saleIds) {
        Integer type = row.getObjType();
        if (Objects.equals(type, FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType())) {
            return containsId(ids, row.getObjId()) || containsId(saleIds, row.getObjId())
                    || snapshot.getProducts().containsKey(row.getObjId()) || snapshot.getRecommendations().containsKey(row.getObjId());
        }
        if (Set.of(FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                        FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                        FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())
                .contains(type)) {
            return snapshot.getProducts().containsKey(row.getObjId()) || snapshot.getRecommendations().containsKey(row.getObjId());
        }
        return Objects.equals(type, FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())
                && snapshot.getQuotations().containsKey(row.getObjId());
    }
}
