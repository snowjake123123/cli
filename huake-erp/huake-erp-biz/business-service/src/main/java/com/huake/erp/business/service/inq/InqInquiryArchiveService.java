package com.huake.erp.business.service.inq;

import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.service.inq.model.InqInquiryArchives;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 在询价头锁之后按 SPU、供货商、SKU 固定次序核验并共享锁档案。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryArchiveService {

    private final InqInquiryDataMapper dataMapper;

    /**
     * 一次性锁全部被引用档案；缺失、跨组织、下架或供货商禁用都拒绝。
     *
     * @param productIds  SPU 标识
     * @param supplierIds 供货商标识
     * @param skuIds      SKU 标识
     * @return 服务端档案快照
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public InqInquiryArchives lock(Collection<Long> productIds, Collection<Long> supplierIds, Collection<Long> skuIds) {
        return load(productIds, supplierIds, skuIds, true);
    }

    /**
     * 预览使用一致快照普通读；执行才在头锁之后取得档案共享锁。
     *
     * @param productIds  SPU 标识
     * @param supplierIds 供货商标识
     * @param skuIds      SKU 标识
     * @param lock        是否执行锁定读
     * @return 服务端档案快照
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public InqInquiryArchives load(Collection<Long> productIds, Collection<Long> supplierIds, Collection<Long> skuIds, boolean lock) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> products = sortedIds(productIds);
        Set<Long> suppliers = sortedIds(supplierIds);
        Set<Long> skus = sortedIds(skuIds);
        InqInquiryArchives archives = new InqInquiryArchives();
        if (!products.isEmpty()) {
            dataMapper.archiveProducts(products, lock).forEach(row -> {
                requireScope(row.getTenantId(), row.getOrgId(), simpleUser);
                if (!Objects.equals(row.getPdType(), ProductTypeEnum.ON_SALE.getType())) {
                    throw new ServiceException(InqErrorCode.E92094);
                }
                archives.getProducts().put(row.getPdId(), row);
            });
            dataMapper.archiveProductUnits(products).forEach(row -> archives.getUnits().put(row.getPdId(), row));
        }
        if (!suppliers.isEmpty()) {
            dataMapper.archiveSuppliers(suppliers, lock).forEach(row -> {
                requireScope(row.getTenantId(), row.getOrgId(), simpleUser);
                if (!Objects.equals(row.getStatus(), BpStatusTypeEnum.ENABLE.getVal())) {
                    throw new ServiceException(InqErrorCode.E92094);
                }
                archives.getSuppliers().put(row.getSupplierId(), row);
            });
        }
        if (!skus.isEmpty()) {
            dataMapper.archiveSkus(skus, lock).forEach(row -> {
                requireScope(row.getTenantId(), row.getOrgId(), simpleUser);
                archives.getSkus().put(row.getSkuPdId(), row);
            });
        }
        if (!archives.getProducts().keySet().containsAll(products) || !archives.getSuppliers().keySet().containsAll(suppliers)) {
            throw new ServiceException(InqErrorCode.E92094);
        }
        if (!archives.getSkus().keySet().containsAll(skus)) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        return archives;
    }

    /**
     * 打印包装仅是SKU档案引用，不能跨SKU或组织；不参与档案包装编辑。
     *
     * @param quotations 最终报价
     * @param lock       是否锁定档案引用
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requirePackages(Collection<InqPurInquiryProductQuotation> quotations, boolean lock) {
        Set<Long> ids = sortedIds(quotations.stream().map(InqPurInquiryProductQuotation::getPrintPackageId).toList());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, PdPackage> packages = dataMapper.archivePackages(ids, lock).stream()
                .collect(Collectors.toMap(PdPackage::getPackageId, Function.identity()));
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        for (InqPurInquiryProductQuotation quotation : quotations) {
            if (!JHLongUtil.isNotNullOrZero(quotation.getPrintPackageId())) {
                continue;
            }
            PdPackage pack = packages.get(quotation.getPrintPackageId());
            if (pack == null || !Objects.equals(pack.getRelatedType(), PdSpuSkuEnum.SKU.getType())
                    || !JHLongUtil.isNotNullOrZero(quotation.getSkuPdId()) || !Objects.equals(pack.getPdId(), quotation.getSkuPdId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            if (!Objects.equals(pack.getTenantId(), simpleUser.getTenantId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
        }
    }

    private Set<Long> sortedIds(Collection<Long> values) {
        Set<Long> ids = new TreeSet<>();
        values.stream().filter(JHLongUtil::isNotNullOrZero).forEach(ids::add);
        return ids;
    }

    private void requireScope(Long tenantId, Long orgId, SimpleUserInfo simpleUser) {
        if (!Objects.equals(tenantId, simpleUser.getTenantId()) || !Objects.equals(orgId, simpleUser.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
    }
}
