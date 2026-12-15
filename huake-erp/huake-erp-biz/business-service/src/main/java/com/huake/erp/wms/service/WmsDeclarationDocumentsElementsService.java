package com.huake.erp.wms.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsElementsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-12-24
 */
@Service
public class WmsDeclarationDocumentsElementsService extends ServiceImpl<WmsDeclarationDocumentsElementsMapper,
        WmsDeclarationDocumentsElements> {
    public WmsDeclarationDocumentsElements getElementsByDocumentId(Long documentId) {
        List<WmsDeclarationDocumentsElements> elements = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsElements>()
                .eq(WmsDeclarationDocumentsElements::getDocumentId, documentId));
        //防止历史数据，不存在此处报错
        return Optional.ofNullable(elements)
                .filter(lst -> !lst.isEmpty())
                .map(lst -> lst.get(0))
                .orElse(null);
    }


    public List<WmsDeclarationDocumentsElements> getElementsByDocumentIds(List<Long> documentIds) {
        List<WmsDeclarationDocumentsElements> elements = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsElements>()
                .in(WmsDeclarationDocumentsElements::getDocumentId, documentIds));
        //防止历史数据，不存在此处报错
        return elements;
    }

    public WmsDeclarationDocumentsElements buildMergedElementsResultByDocumentIds(List<Long> documentIds) {
        List<WmsDeclarationDocumentsElements> elements = getElementsByDocumentIds(documentIds);
        WmsDeclarationDocumentsElements elementsResult = new WmsDeclarationDocumentsElements();

        // 报关类型
        setIfAllEqualForTrade(elementsResult::setDeclarationStatus, elements, WmsDeclarationDocumentsElements::getDeclarationStatus, Objects::nonNull);

        // 海关备案号
        setIfAllEqualForTrade(elementsResult::setCustomsRecordNumber, elements, WmsDeclarationDocumentsElements::getCustomsRecordNumber, StrUtil::isNotBlank);

        // 生产厂家
        setIfAllEqualForTrade(elementsResult::setManufacturer, elements, WmsDeclarationDocumentsElements::getManufacturer, StrUtil::isNotBlank);

        // 集装箱号
        setIfAllEqualForTrade(elementsResult::setContainerNumber, elements, WmsDeclarationDocumentsElements::getContainerNumber, StrUtil::isNotBlank);

        // 船名航次
        setIfAllEqualForTrade(elementsResult::setVoyageNumber, elements, WmsDeclarationDocumentsElements::getVoyageNumber, StrUtil::isNotBlank);

        // 航班号
        setIfAllEqualForTrade(elementsResult::setFlightNumber, elements, WmsDeclarationDocumentsElements::getFlightNumber, StrUtil::isNotBlank);

        // 提运单号
        setIfAllEqualForTrade(elementsResult::setWaybillNumber, elements, WmsDeclarationDocumentsElements::getWaybillNumber, StrUtil::isNotBlank);

        // 批准文号
        setIfAllEqualForTrade(elementsResult::setApprovalNumber, elements, WmsDeclarationDocumentsElements::getApprovalNumber, StrUtil::isNotBlank);

        // 许可证号
        setIfAllEqualForTrade(elementsResult::setLicenseNumber, elements, WmsDeclarationDocumentsElements::getLicenseNumber, StrUtil::isNotBlank);

        // 征免性质
        setIfAllEqualForTrade(elementsResult::setExemptionNature, elements, WmsDeclarationDocumentsElements::getExemptionNature, StrUtil::isNotBlank);

        // 报关单页数
        setIfAllEqualForTrade(elementsResult::setOrderPages, elements, WmsDeclarationDocumentsElements::getOrderPages, Objects::nonNull);

        // 单证代码
        setIfAllEqualForTrade(elementsResult::setDocumentCode, elements, WmsDeclarationDocumentsElements::getDocumentCode, Objects::nonNull);

        // 单证编码
        setIfAllEqualForTrade(elementsResult::setDocumentNo, elements, WmsDeclarationDocumentsElements::getDocumentNo, StrUtil::isNotBlank);

        // 包装种类
        setIfAllEqualForTrade(elementsResult::setPackagingType, elements, WmsDeclarationDocumentsElements::getPackagingType, StrUtil::isNotBlank);

        // 件数
        setIfAllEqualForTrade(elementsResult::setItemCount, elements, WmsDeclarationDocumentsElements::getItemCount, StrUtil::isNotBlank);

        // 随附单证及编号
        setIfAllEqualForTrade(elementsResult::setAttachedDocuments, elements, WmsDeclarationDocumentsElements::getAttachedDocuments, StrUtil::isNotBlank);

        // 净重
        setIfAllEqualForComparable(elementsResult::setBillNetWeight, elements, WmsDeclarationDocumentsElements::getBillNetWeight);

        // 毛重
        setIfAllEqualForComparable(elementsResult::setBillGrossWeight, elements, WmsDeclarationDocumentsElements::getBillGrossWeight);

        // 抛货重量
        setIfAllEqualForComparable(elementsResult::setBillUnloadedWeight, elements, WmsDeclarationDocumentsElements::getBillUnloadedWeight);

        return elementsResult;
    }

    public <T> void setIfAllEqualForTrade(Consumer<T> setter,
                                          List<WmsDeclarationDocumentsElements> elements,
                                          Function<WmsDeclarationDocumentsElements, T> mapper,
                                          Predicate<T> filter) {
        Set<T> uniqueValues = elements.stream()
                .map(mapper)
                .filter(item -> item != null && filter.test(item))
                .collect(Collectors.toSet());
        if (uniqueValues.size() != 1) {
            setter.accept(null);
        } else {
            setter.accept(uniqueValues.iterator().next());
        }
    }

    private static <T extends Comparable<T>> void setIfAllEqualForComparable(Consumer<T> setter,
                                                                             List<WmsDeclarationDocumentsElements> elements,
                                                                             Function<WmsDeclarationDocumentsElements, T> mapper) {
        // 获取所有映射值
        List<T> values = elements.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .distinct()  // 去重，确保所有值相同
                .collect(Collectors.toList());

        if (values.size() == 1) {  // 如果有一个非空的唯一值
            setter.accept(values.get(0));
        } else if (values.isEmpty()) {  // 如果没有非空值
            // 检查是否存在至少一个null值
            boolean allNull = elements.stream().allMatch(p -> mapper.apply(p) == null);
            if (allNull) {
                setter.accept(null);
            } else {
                // 存在一个或多个非空值和一个或多个null值，返回非空值
                setter.accept(elements.stream().map(mapper).filter(Objects::nonNull).findFirst().get());
            }
        } else {  // 如果有超过一个不同的非空值
            setter.accept(null);
        }
    }

    public void deleteWithDocumentIds(List<Long> idList) {
        remove(new LambdaQueryWrapper<>(WmsDeclarationDocumentsElements.class).in(WmsDeclarationDocumentsElements::getDocumentId, idList));
    }
}
