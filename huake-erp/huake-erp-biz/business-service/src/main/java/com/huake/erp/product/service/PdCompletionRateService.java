package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.product.entity.PdBaseIndustry;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.enums.SupplierTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品档案完善率
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-06-25
 */
@Service
@Slf4j
public class PdCompletionRateService {

    @Resource
    private PdInfoSpuService baseService;
    @Resource
    private PdInfoDetailService detailService;
    @Resource
    private PdPriceSpuService priceService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdPackageService packageService;
    @Resource
    private PdBaseIndustryService baseIndustryService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 供货商总的统计数为
     */
    public static final BigDecimal PD_STAT_NUM = new BigDecimal(32);

    /**
     * 完善率统计
     */
    public void productArchiveCompletionRate() {
        List<PdInfoSpu> pdInfoSpus = baseService.getBaseMapper().queryAll();
        Lists.partition(pdInfoSpus, NumberConstants.HALF_HOURS_SECONDS).forEach(this::nonTransactionalExecute);
    }

    /**
     * 非事务执行 统计完善率
     *
     * @param baseList 供货商基础信息集合
     */
    private void nonTransactionalExecute(List<PdInfoSpu> baseList) {
        Set<Long> pdIds = baseList.stream().map(PdInfoSpu::getPdId).collect(Collectors.toSet());
        // 查询产品详细信息
        List<PdInfoDetail> detailsList = detailService.listByIds(pdIds);
        // 查询产品指导价
        List<PdPriceSpu> priceList = priceService.list(new LambdaQueryWrapper<PdPriceSpu>().in(PdPriceSpu::getPdId, pdIds));
        // 查询主供货商
        List<PdInfoSku> pdInfoSkuList = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                .in(PdInfoSku::getPdId, pdIds)
                .eq(PdInfoSku::getSupplierType, SupplierTypeEnum.PURCHASE.getType()));
        // 查询包装信息
        List<PdPackage> packageList = packageService.list(new LambdaQueryWrapper<PdPackage>()
                .in(PdPackage::getPdId, pdIds));
        // 查询主营行业
        List<PdBaseIndustry> baseIndustryList = baseIndustryService.list(new LambdaQueryWrapper<PdBaseIndustry>()
                .in(PdBaseIndustry::getPdId, pdIds));
        // 查询产品主图
        List<PdImgAlbumRelation> pdImgList = imgAlbumRelationService.list(new LambdaQueryWrapper<PdImgAlbumRelation>()
                .in(PdImgAlbumRelation::getPdId, pdIds));
        // 计算基础信息已填写字段数
        Map<Long, Integer> productMap = getBaseNumber(baseList);
        // 计算客户详细信息已填写字段数
        getDetailNumber(detailsList, productMap);
        // 主营行业统计
        getIndustryNumber(baseIndustryList, productMap);
        // 产品指导价统计
        getPriceNum(priceList, productMap);
        // 主供货商统计
        getMainSupplierNum(pdInfoSkuList, productMap);
        // 包裹信息统计
        getPackageNumber(packageList, productMap);
        // 产品主图统计
        getPdMainImg(pdImgList, productMap);

        threadPoolTaskExecutor.execute(() -> {
            int count = 0;
            for (PdInfoSpu i : baseList) {
                Integer fieldNum = productMap.get(i.getPdId());
                if (Objects.nonNull(fieldNum)) {
                    BigDecimal temp = new BigDecimal(fieldNum).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                            .divide(PD_STAT_NUM, NumberConstants.TWO, RoundingMode.HALF_UP);
                    i.setPerfectionRate(temp.toString());
                    baseService.getBaseMapper().updatePerfectionRateByPdId(i.getPdId(), temp.toString(), i.getOrgId());
                    log.info(">>>> {}", count++);
                } else {
                    i.setPerfectionRate("0");
                }
            }
        });

//        threadPoolTaskExecutor.execute(() -> baseService.updateBatchById(baseList));
    }

    public BigDecimal nonTransactionalExecute(PdInfoSpu base) {
        Long pdId = base.getPdId();
        long totalField = 0;
        // 基础信息
        Integer baseNumber = getBaseNumber(base);
        totalField += baseNumber;

        // 详细信息
        PdInfoDetail detail = detailService.selectById(pdId);
        Integer detailNumber = getDetailNumber(detail);
        totalField += detailNumber;

        // 产品指导价
        long priceNum = priceService.selectByPdId(pdId);
        totalField += priceNum;

        //sku供货商
        long supplierNum = pdInfoSkuService.getBaseMapper().selectSupplyCountByPdId(pdId);
        totalField += supplierNum;

        // 包装信息
        List<PdPackage> packageList = packageService.getByPdId(pdId);
        for (PdPackage pdPackage : packageList) {
            Integer packageNumber = getPackageNumber(pdPackage);
            totalField += packageNumber;
        }

        // 主营行业
        long industryNum = baseIndustryService.countByPdId(pdId);
        totalField += industryNum;


        // 产品主图
        long imgAlbumNum = imgAlbumRelationService.countByPdId(pdId);
        totalField += imgAlbumNum;

        return new BigDecimal(totalField).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                .divide(PD_STAT_NUM, NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    private void getPdMainImg(List<PdImgAlbumRelation> pdImgList, Map<Long, Integer> productMap) {
        if (CollUtil.isEmpty(pdImgList)) {
            return;
        }
        Map<Long, List<PdImgAlbumRelation>> pdSupplierMap = pdImgList.stream()
                .collect(Collectors.groupingBy(PdImgAlbumRelation::getPdId));
        for (Map.Entry<Long, List<PdImgAlbumRelation>> entry : pdSupplierMap.entrySet()) {
            Integer integer = productMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            productMap.put(entry.getKey(), integer + 1);
        }
    }

    private void getMainSupplierNum(List<PdInfoSku> pdInfoSkuList, Map<Long, Integer> productMap) {
        if (CollUtil.isEmpty(pdInfoSkuList)) {
            return;
        }
        Map<Long, List<PdInfoSku>> pdSupplierMap = pdInfoSkuList.stream()
                .collect(Collectors.groupingBy(PdInfoSku::getPdId));
        for (Map.Entry<Long, List<PdInfoSku>> entry : pdSupplierMap.entrySet()) {
            Integer integer = productMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            productMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 获取客户基础信息已填写字段数
     *
     * @param baseList 供货商基础信息
     * @return 客户已填写字段数统计
     */
    private Map<Long, Integer> getBaseNumber(List<PdInfoSpu> baseList) {
        Map<Long, Integer> result = Maps.newHashMap();
        baseList.forEach(base -> {
            int count = notBlankCount(base.getSpecsCnName(), base.getSpecsEnName());
            count += notNullCount(base.getBrandId(), base.getPdType());
            result.put(base.getPdId(), count);
        });
        return result;
    }

    private Integer getBaseNumber(PdInfoSpu base) {
        int count = notBlankCount(base.getSpecsCnName(), base.getSpecsEnName());
        count += notNullCount(base.getBrandId(), base.getPdType());
        return count;
    }

    /**
     * 获取客户详细信息已填写字段数
     *
     * @param detailList 客户基础信息
     */
    private void getDetailNumber(List<PdInfoDetail> detailList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(detailList)) {
            return;
        }
        for (PdInfoDetail detail : detailList) {
            int count = notBlankCount(detail.getCustomsCnName(), detail.getCustomsCode(), detail.getCustomsEnName(),
                    detail.getPlaceOrigin(), detail.getMeterUnitName(), detail.getRemark());
            count += notNullCount(detail.getValueAddedTax(), detail.getTaxRefundRate(), detail.getCountryId());

            Integer integer = supplierMap.get(detail.getPdId());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(detail.getPdId(), integer + count);
        }
    }

    private Integer getDetailNumber(PdInfoDetail detail) {
        if (Objects.isNull(detail)) {
            return 0;
        }
        int count = notBlankCount(detail.getCustomsCnName(), detail.getCustomsCode(), detail.getCustomsEnName(),
                detail.getPlaceOrigin(), detail.getMeterUnitName(), detail.getRemark());
        count += notNullCount(detail.getValueAddedTax(), detail.getTaxRefundRate(), detail.getCountryId());
        return count;
    }

    /**
     * 获取客户详细信息已填写字段数
     *
     * @param detailList 客户基础信息
     */
    private void getPackageNumber(List<PdPackage> detailList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(detailList)) {
            return;
        }
        for (PdPackage detail : detailList) {
            int count = notBlankCount(detail.getNetWeightUnit(), detail.getGrossWeightUnit(),
                    detail.getPackageNetWeightUnit(), detail.getPackageGrossWeightUnit(), detail.getPackageUnit(),
                    detail.getLengthUnitName(), detail.getVolumeUnitName());
            count += notNullCount(detail.getNetWeight(), detail.getGrossWeight(),
                    detail.getPackageNetWeight(), detail.getPackageGrossWeight(),
                    detail.getPackageCount(), detail.getLength(), detail.getWidth(), detail.getHeight());

            Integer integer = supplierMap.get(detail.getPdId());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(detail.getPdId(), integer + count);
        }
    }

    private Integer getPackageNumber(PdPackage pdPackage) {
        if (Objects.isNull(pdPackage)) {
            return 0;
        }
        int count = notBlankCount(pdPackage.getNetWeightUnit(), pdPackage.getGrossWeightUnit(),
                pdPackage.getPackageNetWeightUnit(), pdPackage.getPackageGrossWeightUnit(),
                pdPackage.getPackageUnit(),
                pdPackage.getLengthUnitName(), pdPackage.getVolumeUnitName());
        count += notNullCount(pdPackage.getNetWeight(), pdPackage.getGrossWeight(),
                pdPackage.getPackageNetWeight(), pdPackage.getPackageGrossWeight(),
                pdPackage.getPackageCount(), pdPackage.getLength(), pdPackage.getWidth(), pdPackage.getHeight());
        return count;
    }

    /**
     * 主营行业统计
     *
     * @param industryList 主营行业
     * @param supplierMap  客户已填写字段数统计
     */
    private void getIndustryNumber(List<PdBaseIndustry> industryList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(industryList)) {
            return;
        }
        Map<Long, List<PdBaseIndustry>> incustryMap = industryList.stream()
                .filter(industry -> !Objects.equals(industry.getIndustryId(), NumberConstants.LONG_ZERO))
                .collect(Collectors.groupingBy(PdBaseIndustry::getPdId));
        for (Map.Entry<Long, List<PdBaseIndustry>> entry : incustryMap.entrySet()) {
            Integer integer = supplierMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(entry.getKey(), integer + 1);
        }
    }

    private Integer getIndustryNumber(List<PdBaseIndustry> industryList) {
        if (CollUtil.isEmpty(industryList)) {
            return 0;
        }
        return 1;
    }

    /**
     * 联系人统计
     */
    private void getPriceNum(List<PdPriceSpu> priceList, Map<Long, Integer> productMap) {
        if (CollUtil.isEmpty(priceList)) {
            return;
        }
        Map<Long, List<PdPriceSpu>> contactMap = priceList.stream()
                .collect(Collectors.groupingBy(PdPriceSpu::getPdId));
        for (Map.Entry<Long, List<PdPriceSpu>> entry : contactMap.entrySet()) {
            Integer integer = productMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            productMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 统计字段数据不为空的数据
     *
     * @param values 字段信息
     * @return 统计字段数据
     */
    private int notBlankCount(String... values) {
        int result = 0;
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                result++;
            }
        }
        return result;
    }

    /**
     * 统计字段数据不为空的数据
     *
     * @param objs 字段信息
     * @return 统计字段数据
     */
    private int notNullCount(Object... objs) {
        int result = 0;
        for (Object obj : objs) {
            if (Objects.nonNull(obj)) {
                result++;
            }
        }
        return result;
    }


}
