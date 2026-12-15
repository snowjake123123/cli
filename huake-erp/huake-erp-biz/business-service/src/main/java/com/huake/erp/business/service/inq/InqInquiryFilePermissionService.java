package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.service.inq.model.InqLegacyWriteScope;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文件对象批量所属发现与锁后授权，合并后沿用保留单权限。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryFilePermissionService {

    private static final Set<Integer> TYPES = Set.of(
            FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
            FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
            FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
            FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(),
            FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType(),
            FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());
    private final InqInquiryWriteMapper writeMapper;
    private final InqInquiryDataMapper dataMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;

    /**
     * 每次发现均从真实对象读取归属，锁后重读防止并发合并或转换改挂。
     *
     * @param scope 当前请求发现范围
     * @return 文件对象真实归属
     */
    public Map<String, Map<String, Object>> discover(InqLegacyWriteScope scope) {
        List<BizFileReq> requests = inquiryFiles(scope.getFiles());
        if (requests.isEmpty()) {
            return Map.of();
        }
        Map<String, BizFileReq> unique = new HashMap<>();
        for (BizFileReq request : requests) {
            if (!JHLongUtil.isNotNullOrZero(request.getObjId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            unique.putIfAbsent(key(request), request);
        }
        Map<String, Map<String, Object>> owners = new HashMap<>();
        for (Map<String, Object> owner : writeMapper.fileOwners(unique.values())) {
            String key = owner.get("obj_type") + ":" + owner.get("obj_id");
            if (owners.putIfAbsent(key, owner) != null) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            add(scope.getPurchaseIds(), number(owner.get("purchase_id")));
            add(scope.getSaleIds(), number(owner.get("sale_id")));
        }
        if (!owners.keySet().equals(unique.keySet())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        return owners;
    }

    /**
     * 全批校验权限与文件授权，并只接纳文件可编辑字段。
     *
     * @param scope  原请求范围
     * @param write  已持头锁
     * @param before 当前聚合资料
     */
    public void validate(InqLegacyWriteScope scope, InqInquiryWriteContext write, InqInquirySnapshot before) {
        Map<String, Map<String, Object>> owners = discover(scope);
        if (owners.isEmpty()) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> users = accessService.currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        Set<Long> products = owners.values().stream().map(owner -> number(owner.get("product_id")))
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Map<Long, Map<String, Object>> permissions = products.isEmpty() ? Map.of()
                : writeMapper.fileProductPermissions(products, users, simpleUser.getOrgId(), manager).stream()
                .collect(Collectors.toMap(row -> number(row.get("product_id")), Function.identity()));
        List<BizFileReq> requests = inquiryFiles(scope.getFiles());
        Set<Long> fileIds = requests.stream().flatMap(request -> request.getAddFileList().stream())
                .map(SysFileRelated::getFileId).collect(Collectors.toSet());
        Map<Long, SysFile> files = fileIds.isEmpty() ? Map.of() : dataMapper.bindableFiles(fileIds).stream()
                .collect(Collectors.toMap(SysFile::getFileId, Function.identity()));
        if (!files.keySet().containsAll(fileIds)) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        Set<String> changedObjects = new HashSet<>();
        for (BizFileReq request : requests) {
            if (!changedObjects.add(key(request))) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            Set<Long> additions = new HashSet<>();
            for (SysFileRelated row : request.getAddFileList()) {
                boolean alreadyBound = before.getFiles().values().stream().anyMatch(original ->
                        Objects.equals(original.getFileId(), row.getFileId()) && Objects.equals(original.getObjId(), request.getObjId())
                                && Objects.equals(original.getObjType(), request.getObjType()));
                boolean alsoTouched = request.getUpdateFileList().stream().anyMatch(update -> {
                    SysFileRelated original = before.getFiles().get(update.getRelatedId());
                    return original != null && Objects.equals(original.getFileId(), row.getFileId());
                }) || request.getDeleteIdList().stream().anyMatch(id -> {
                    SysFileRelated original = before.getFiles().get(id);
                    return original != null && Objects.equals(original.getFileId(), row.getFileId());
                });
                if (!additions.add(row.getFileId()) || alsoTouched) {
                    throw new ServiceException(InqErrorCode.E92099);
                }
            }
            Map<String, Object> owner = owners.get(key(request));
            requireEditable(request, owner, permissions, write, before, users);
            requireRelations(request, before);
            // 新增关联身份和公共字段由框架/保存服务生成，客户端不能把既有主键搬到别的对象。
            request.getAddFileList().forEach(row -> {
                SysFile file = files.get(row.getFileId());
                row.setRelatedId(null);
                row.setObjId(request.getObjId());
                row.setObjType(request.getObjType());
                row.setFileRealName(file.getFileRealName());
                row.setTenantId(simpleUser.getTenantId());
                row.setOrgId(simpleUser.getOrgId());
            });
        }
    }

    /**
     * 按保留单权限批量返回可读文件对象，报价附件按价格或已发布销售权限读取。
     *
     * @param requests 去重后的真实文件对象
     * @return 文件类型与对象主键组成的可读集合
     */
    public Set<String> readableObjects(List<BizFileReq> requests) {
        InqLegacyWriteScope scope = new InqLegacyWriteScope();
        scope.setFiles(requests);
        Map<String, Map<String, Object>> owners = discover(scope);
        if (owners.isEmpty()) {
            return Set.of();
        }
        Set<Long> users = accessService.currentUserIds();
        Map<Long, InqPurInquirySheet> heads = scope.getPurchaseIds().isEmpty() ? Map.of()
                : writeMapper.findPurchaseHeads(scope.getPurchaseIds()).stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        if (!heads.keySet().containsAll(scope.getPurchaseIds())) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        heads.values().forEach(head -> {
            accessService.requireScope(head);
            add(scope.getSaleIds(), head.getSourceOrderId());
        });
        Set<Long> saleIds = accessService.visibleSaleIds(scope.getSaleIds());
        Set<Long> visibleHeads = accessService.visibleIds(scope.getPurchaseIds());
        Map<String, Map<String, Object>> permissions = accessService.permissions(scope.getPurchaseIds());
        Set<String> priceProducts = scope.getPurchaseIds().isEmpty() ? Set.of()
                : accessService.readablePriceProducts(scope.getPurchaseIds());
        Map<Long, InqPurInquiryProductQuotation> quotes = scope.getPurchaseIds().isEmpty() ? Map.of()
                : dataMapper.quotations(scope.getPurchaseIds()).stream()
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
        Set<String> readable = new HashSet<>();
        for (BizFileReq request : inquiryFiles(requests)) {
            Map<String, Object> owner = owners.get(key(request));
            Long purchaseId = number(owner.get("purchase_id"));
            InqPurInquirySheet head = heads.get(purchaseId);
            boolean sale = saleIds.contains(number(owner.get("sale_id")));
            boolean manualOwner = head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                    && users.contains(head.getPreparedBy());
            if (head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()) && !manualOwner) {
                continue;
            }
            Long quotationId = number(owner.get("quotation_id"));
            Long productId = number(owner.get("recommendation_id"));
            int type = productId == null ? PdSpuSkuEnum.SPU.getType() : PdSpuSkuEnum.SKU.getType();
            if (productId == null) {
                productId = number(owner.get("product_id"));
            }
            boolean allowed;
            if (quotationId != null) {
                InqPurInquiryProductQuotation quote = quotes.get(quotationId);
                allowed = quote != null && (manualOwner || users.contains(quote.getPurchaseQuoterId())
                        || priceProducts.contains(accessService.key(quote.getSpuPdType(), quote.getPdInfoId())));
                // 报价文件所属发现需从真实采购头补销售归属，未发布手动新增单资料不向销售开放。
                allowed = allowed || (quote != null && head != null && saleIds.contains(head.getSourceOrderId())
                        && !Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
            } else if (productId != null) {
                Map<String, Object> permission = permissions.get(accessService.key(type, productId));
                allowed = manualOwner || sale || (permission != null && (flag(permission.get("product_edit"))
                        || flag(permission.get("quotation_owned"))));
            } else {
                allowed = manualOwner || sale || visibleHeads.contains(purchaseId);
            }
            if (allowed) {
                readable.add(key(request));
            }
        }
        return readable;
    }

    private boolean flag(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Number number
                && number.intValue() == YesNoEnum.YES.getValue());
    }

    private void requireEditable(BizFileReq request, Map<String, Object> owner, Map<Long, Map<String, Object>> permissions,
                                 InqInquiryWriteContext write, InqInquirySnapshot before, Set<Long> users) {
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        Long purchaseId = number(owner.get("purchase_id"));
        if (JHLongUtil.isNotNullOrZero(purchaseId) && Objects.equals(write.getPurchaseHeads().get(purchaseId).getSheetStatus(),
                BizInquiryStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        Long quotationId = number(owner.get("quotation_id"));
        InqPurInquirySheet head = write.getPurchaseHeads().get(purchaseId);
        if (head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            // 手动新增单报价人为空，文件操作仍按制单人层级鉴权，不误用正式单报价人条件。
            accessService.requirePersonal(head);
            InqPurInquiryProductQuotation quote = before.getQuotations().get(quotationId);
            Long productId = number(owner.get("product_id"));
            if ((JHLongUtil.isNotNullOrZero(quotationId) && (quote == null
                    || Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())))
                    || (JHLongUtil.isNotNullOrZero(productId) && (!before.getProducts().containsKey(productId)
                    || Objects.equals(before.getProducts().get(productId).getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            return;
        }
        if (JHLongUtil.isNotNullOrZero(quotationId)) {
            InqPurInquiryProductQuotation quote = before.getQuotations().get(quotationId);
            if (quote == null || Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                    || (!manager && !users.contains(quote.getPurchaseQuoterId()))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            return;
        }
        Long productId = number(owner.get("product_id"));
        boolean sale = Set.of(FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                        FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())
                .contains(request.getObjType()) && JHLongUtil.isNotNullOrZero(number(owner.get("sale_id")));
        if (JHLongUtil.isNotNullOrZero(productId)) {
            Map<String, Object> permission = permissions.get(productId);
            if (permission == null || Objects.equals(number(permission.get("is_quoted")),
                    BizInquiryProductQuotationStatusEnum.INVALID.getValue().longValue())
                    || !Boolean.TRUE.equals(permission.get(sale ? "sale_edit" : "purchase_edit"))
                    && !Objects.equals(number(permission.get(sale ? "sale_edit" : "purchase_edit")),
                    YesNoEnum.YES.getValue().longValue())) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            if (sale) {
                scopeSalesProduct(write, productId);
            }
        } else if (!manager && sale && !users.contains(write.getSaleHeads().get(number(owner.get("sale_id"))).getPreparedBy())) {
            throw new ServiceException(InqErrorCode.E92015);
        } else if (!sale && JHLongUtil.isNotNullOrZero(purchaseId)) {
            accessService.requireEditable(List.of(purchaseId));
        }
    }

    private void scopeSalesProduct(InqInquiryWriteContext write, Long productId) {
        write.getSalesFileProductIds().add(productId);
    }

    private void requireRelations(BizFileReq request, InqInquirySnapshot before) {
        Set<Long> changes = new HashSet<>();
        for (Long relatedId : request.getDeleteIdList()) {
            requireRelation(request, before.getFiles().get(relatedId));
            if (!changes.add(relatedId)) {
                throw new ServiceException(InqErrorCode.E92099);
            }
        }
        List<SysFileRelated> sanitized = new ArrayList<>();
        for (SysFileRelated update : request.getUpdateFileList()) {
            SysFileRelated original = before.getFiles().get(update.getRelatedId());
            requireRelation(request, original);
            if (!changes.add(update.getRelatedId()) || (JHLongUtil.isNotNullOrZero(update.getFileId())
                    && !Objects.equals(update.getFileId(), original.getFileId()))) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            // 更新只允许改显示名、备注和主图，不允许借文件接口改归属、上传者或文件身份。
            SysFileRelated safe = BeanUtil.copyProperties(original, SysFileRelated.class);
            safe.setObjFileName(update.getObjFileName());
            safe.setRemarks(update.getRemarks());
            safe.setIsMain(update.getIsMain());
            sanitized.add(safe);
        }
        request.setUpdateFileList(sanitized);
    }

    private void requireRelation(BizFileReq request, SysFileRelated row) {
        if (row == null || !Objects.equals(row.getObjType(), request.getObjType()) || !Objects.equals(row.getObjId(), request.getObjId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
    }

    private List<BizFileReq> inquiryFiles(List<BizFileReq> requests) {
        if (requests == null || requests.size() > 200 || requests.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        List<BizFileReq> files = requests.stream().filter(request -> request.getObjType() != null && TYPES.contains(request.getObjType())).toList();
        for (BizFileReq file : files) {
            if (file.getAddFileList() == null || file.getUpdateFileList() == null || file.getDeleteIdList() == null
                    || file.getAddFileList().size() + file.getUpdateFileList().size() + file.getDeleteIdList().size() > 500
                    || file.getAddFileList().stream().anyMatch(Objects::isNull)
                    || file.getUpdateFileList().stream().anyMatch(Objects::isNull)
                    || file.getDeleteIdList().stream().anyMatch(Objects::isNull)) {
                throw new ServiceException(InqErrorCode.E92100);
            }
        }
        return files;
    }

    private Long number(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private void add(Collection<Long> ids, Long id) {
        if (JHLongUtil.isNotNullOrZero(id)) {
            ids.add(id);
        }
    }

    private String key(BizFileReq request) {
        return request.getObjType() + ":" + request.getObjId();
    }
}
