package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.util.DecimalToBase36;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.dao.PdInfoSkuMapper;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.util.PdCodeUtil;
import com.huake.erp.product.vo.req.PdSkuUpsertVo;
import com.huake.erp.product.vo.req.PdSupplierPriceReqVo;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.resp.PdBarcodeSummaryRespVo;
import com.huake.erp.product.vo.resp.PdBomProductInfoRespVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.PdSkuPdCodeVo;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.product.vo.resp.PdSupplierDetailVo;
import com.huake.erp.product.vo.resp.ProductPackageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品供货商关联表(PdInfoSku)表服务实现类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Slf4j
@Service
public class PdInfoSkuService extends ServiceImpl<PdInfoSkuMapper, PdInfoSku> {
    @Resource
    private PdPriceSkuService pdPriceSkuService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private PdInfoSpuMapper pdInfoSpuMapper;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PdSkuBarcodeMapper pdSkuBarcodeMapper;

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<PdSupplierDetailVo> getPdSkuById(Long id) {
        // 组织参与查询条件，其它组织的sku查不到即按无数据处理
        PdSupplierDetailVo pdSupplier = baseMapper.getPdSkuById(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(pdSupplier)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(pdSupplier);
    }

    public Page<PdSkuPageVo> getPdSkuPage(PdSupplierReqVo reqVo) {
        Page<PdSkuPageVo> pdSkuList = baseMapper.getPdSkuList(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isEmpty(pdSkuList.getRecords())) {
            return pdSkuList;
        }
        // 包装信息
        List<Long> skuPdIds = pdSkuList.getRecords().stream()
                .map(PdSkuPageVo::getSkuPdId).toList();
        List<PdPriceSku> pdPriceSkus = pdPriceSkuService.getPdPriceListBySkuPdIds(skuPdIds);
        Map<Long, List<PdPriceSku>> priceMap = pdPriceSkus.stream().collect(Collectors.groupingBy(PdPriceSku::getSkuPdId));
        // 查询产品sku包装信息
        List<PdPackage> skuPackages = pdPackageService.getPackageByPdIds(skuPdIds, PdSpuSkuEnum.SKU.getType());
        Map<Long, List<PdPackage>> skupackageMap = skuPackages.stream().collect(Collectors.groupingBy(PdPackage::getPdId));
        List<Long> relatedInvs = wmsInvRemoteQueryService.skuRelatedInvs(skuPdIds);
        List<Long> relatedPurchases = baseMapper.skuRelatedPurchases(skuPdIds);
        List<Long> relatedSupplyPlans = baseMapper.skuRelatedSupplyPlans(skuPdIds);
        Map<Long, List<BizFileResp>> fileMap = fileRelatedSearchService.getFullFileMapByObjId(skuPdIds, FileObjTypeEnum.PRODUCT_SKU_FILE.getObjType());
        pdSkuList.getRecords().forEach(pdSkuPageVo -> {
            pdSkuPageVo.setPriceList(priceMap.get(pdSkuPageVo.getSkuPdId()));
            pdSkuPageVo.setPackageInfos(skupackageMap.get(pdSkuPageVo.getSkuPdId()));
            pdSkuPageVo.setAllSpecs(pdSkuPageVo.getSpecsPdCn() + pdSkuPageVo.getReplenishSpecs());
            if (relatedInvs.contains(pdSkuPageVo.getSkuPdId())
                    || relatedPurchases.contains(pdSkuPageVo.getSkuPdId())
                    || relatedSupplyPlans.contains(pdSkuPageVo.getSkuPdId())) {
                pdSkuPageVo.setIsCitations(Boolean.TRUE);
            }
            pdSkuPageVo.setFileResp(fileMap.getOrDefault(pdSkuPageVo.getSkuPdId(), new ArrayList<>()));
        });
        return pdSkuList;
    }

    /**
     * 列表查询
     *
     * @param pdSupplier 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<PdSkuPageVo>> getPdSkuList(PdSupplierReqVo pdSupplier) {
        List<PdSkuPageVo> skuList = listPdSupplierList(pdSupplier);
        if (CollUtil.isEmpty(skuList)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 包装信息
        List<Long> skuPdIds = skuList.stream()
                .map(PdSkuPageVo::getSkuPdId).toList();
        List<PdPriceSku> pdPriceSkus = pdPriceSkuService.getPdPriceListBySkuPdIds(skuPdIds);
        Map<Long, List<PdPriceSku>> priceMap = pdPriceSkus.stream().collect(Collectors.groupingBy(PdPriceSku::getSkuPdId));
        List<PdPackage> skuPackages = pdPackageService.getPackageByPdIds(skuPdIds, PdSpuSkuEnum.SKU.getType());
        Map<Long, List<PdPackage>> skupackageMap = skuPackages.stream().collect(Collectors.groupingBy(PdPackage::getPdId));
        List<Long> relatedInvs = wmsInvRemoteQueryService.skuRelatedInvs(skuPdIds);
        List<Long> relatedPurchases = baseMapper.skuRelatedPurchases(skuPdIds);
        List<Long> relatedSupplyPlans = baseMapper.skuRelatedSupplyPlans(skuPdIds);
        // 条码总数聚合：按 SKU 统计，同一 SKU 在多个供货商行出现时共享同一组条码，不按供货商复制
        Map<Long, Long> barcodeCountMap = pdSkuBarcodeMapper
                .selectBarcodeCounts(skuPdIds, user.getOrgId())
                .stream().collect(Collectors.toMap(PdBarcodeSummaryRespVo::getSkuPdId,
                        PdBarcodeSummaryRespVo::getMaintainedCount, (a, b) -> a));
        skuList.forEach(pdSkuPageVo -> {
            pdSkuPageVo.setPriceList(priceMap.get(pdSkuPageVo.getSkuPdId()));
            pdSkuPageVo.setPackageInfos(skupackageMap.get(pdSkuPageVo.getSkuPdId()));
            pdSkuPageVo.setAllSpecs(pdSkuPageVo.getSpecsPdCn() + pdSkuPageVo.getReplenishSpecs());
            if (relatedInvs.contains(pdSkuPageVo.getSkuPdId())
                    || relatedPurchases.contains(pdSkuPageVo.getSkuPdId())
                    || relatedSupplyPlans.contains(pdSkuPageVo.getSkuPdId())) {
                pdSkuPageVo.setIsCitations(Boolean.TRUE);
            }
            // 有效 SKU 带条码总数（可为 0）；失效 SKU 保持 null，前端显示 —
            if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), pdSkuPageVo.getIsEnabled())) {
                pdSkuPageVo.setBarcodeCount(barcodeCountMap.getOrDefault(pdSkuPageVo.getSkuPdId(), 0L));
            }
        });
        return BaseResult.ofSuccess(skuList);
    }

    /**
     * 修改数据
     *
     * @param pdSkuUpsertVo 实例对象
     */
    public void update(PdSkuUpsertVo pdSkuUpsertVo) {
        PdInfoSku pdInfoSku = getById(pdSkuUpsertVo.getSkuPdId());
        if (Objects.isNull(pdInfoSku)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        BeanUtil.copyProperties(pdSkuUpsertVo, pdInfoSku);
        baseMapper.updateById(pdInfoSku);
        pdPriceSkuService.updateBatch(pdSkuUpsertVo.getSkuPdId(), pdSkuUpsertVo.getPriceList());
        //  包装单位修改
        pdPackageService.edit(pdSkuUpsertVo.getSkuPdId(), pdSkuUpsertVo.getPackageInfos(), PdSpuSkuEnum.SKU.getType());
        if (CollUtil.isNotEmpty(pdSkuUpsertVo.getFileReq())) {
            sysFileService.updateFileRelated(pdSkuUpsertVo.getFileReq(), pdSkuUpsertVo.getSkuPdId());
        }
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        removeBatchByIds(idList);
        pdPriceSkuService.remove(new LambdaQueryWrapper<PdPriceSku>().in(PdPriceSku::getSkuPdId, idList));
        return BaseResult.ofSuccess();
    }

    /**
     * 通过产品删除数据
     *
     * @param pdIdList 产品主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteByPdIdList(List<Long> pdIdList) {
        if (CollUtil.isEmpty(pdIdList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaQueryWrapper<PdInfoSku> lqw = new LambdaQueryWrapper<>();
        lqw.in(PdInfoSku::getPdId, pdIdList);
        List<PdInfoSku> list = list(lqw);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess();
        }
        remove(lqw);
        pdPriceSkuService.remove(new LambdaQueryWrapper<PdPriceSku>().in(PdPriceSku::getSkuPdId,
                list.stream().map(PdInfoSku::getSkuPdId).toList()));

        return BaseResult.ofSuccess();
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 供货商
     * @param pdId        pdId
     */
    public List<PdInfoSku> saveAll(Long pdId, String pdCode, List<PdSkuUpsertVo> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return new ArrayList<>();
        }
        Integer skuMaxNum = getSkuMaxNum(pdId);
        AtomicInteger skuNumRecord = new AtomicInteger(skuMaxNum);
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        Date createTime = new Date();
        List<BizFileReq> fileReq = new ArrayList<>();
        List<PdInfoSku> pdInfoSkus = CollUtil.trans(insertDatas, c -> {
            PdInfoSku pdInfoSku = new PdInfoSku();
            BeanUtil.copyProperties(c, pdInfoSku);
            pdInfoSku.setPdId(pdId);
            skuNumRecord.getAndIncrement();
            pdInfoSku.setSkuPdCode(pdCode + "-" + DecimalToBase36.fillWithZero(skuNumRecord.get(), 2));
            pdInfoSku.setSkuPdId(IdWorker.getId());
            pdInfoSku.setTenantId(loginUser.getTenantId());
            pdInfoSku.setOrgId(loginUser.getOrgId());
            pdInfoSku.setCreateBy(loginUser.getUserId());
            pdInfoSku.setUpdateBy(loginUser.getUserId());
            pdInfoSku.setCreateTime(createTime);
            pdInfoSku.setUpdateTime(createTime);
            pdInfoSku.setIsEnabled(EnableDisableEnum.ENABLE.getValue());
            if (CollUtil.isNotEmpty(c.getPriceList())) {
                c.getPriceList().forEach(pdPriceSku -> pdPriceSku.setSkuPdId(pdInfoSku.getSkuPdId()));
            }
            if (CollUtil.isNotEmpty(c.getPackageInfos())) {
                List<PdPackage> packageInfos = c.getPackageInfos();
                for (PdPackage packageInfo : packageInfos) {
                    packageInfo.setPackageId(IdWorker.getId());
                    packageInfo.setPdId(pdInfoSku.getSkuPdId());
                    packageInfo.setRelatedType(PdSpuSkuEnum.SKU.getType());
                    packageInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                    packageInfo.setCreateBy(loginUser.getUserId());
                    packageInfo.setTenantId(loginUser.getTenantId());
                    packageInfo.setCreateTime(createTime);
                }
            }
            if (CollUtil.isNotEmpty(c.getFileReq())) {
                c.getFileReq().forEach(file -> {
                    file.setObjId(pdInfoSku.getSkuPdId());
                    fileReq.add(file);
                });
            }
            return pdInfoSku;
        }).stream().collect(Collectors.toList());
        baseMapper.insertBatch(pdInfoSkus);
        // 指导价、
        List<PdPriceSku> pdPriceSkus = insertDatas.stream()
                .filter(c -> CollUtil.isNotEmpty(c.getPriceList()))
                .flatMap(v -> v.getPriceList().stream())
                .toList();
        if (CollUtil.isNotEmpty(pdPriceSkus)) {
            pdPriceSkuService.saveAll(pdPriceSkus);
        }
        //包装单位处理
        List<PdPackage> pdPackages = insertDatas.stream()
                .map(PdSkuUpsertVo::getPackageInfos)
                .filter(CollUtil::isNotEmpty)
                .flatMap(List::stream)
                .toList();
        if (CollUtil.isNotEmpty(pdPackages)) {
            pdPackageService.saveBatch(pdPackages);
        }
        if (CollUtil.isNotEmpty(fileReq)) {
            sysFileService.updateFileRelated(fileReq);
        }
        return pdInfoSkus;
    }

    /**
     * 批量修改
     *
     * @param pdId     pdId
     * @param pdCode   产品编码
     * @param newDatas 联系人集合
     * @return 本次新增的产品SKU
     */
    @Transactional(rollbackFor = Exception.class)
    public List<PdInfoSku> updateBatch(Long pdId, String pdCode, @Validated List<PdSkuUpsertVo> newDatas) {
        List<PdSkuPageVo> oldDatas = listPdSupplierList(new PdSupplierReqVo(pdId));
        checkSkuData(newDatas, oldDatas);
        List<Long> upIds = new ArrayList<>();
        List<PdInfoSku> pdInfoAddSkus = new ArrayList<>();
        if (CollUtil.isNotEmpty(newDatas)) {
            List<PdSkuUpsertVo> insertDatas = newDatas.stream().filter(d -> Objects.isNull(d.getSkuPdId())
                            || Objects.equals(d.getSkuPdId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                pdInfoAddSkus = this.saveAll(pdId, pdCode, insertDatas);
                // 设置SPU最大流水号
                updateSpuMaxNum(pdId);
            }
            List<PdSkuUpsertVo> updateDatas = newDatas.stream().filter(d -> Objects.nonNull(d.getSkuPdId())
                            && !Objects.equals(d.getSkuPdId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    update(u);
                    upIds.add(u.getSkuPdId());
                });
            }
        }
        List<PdSkuPageVo> removeDatas = oldDatas.stream().filter(o -> !upIds.contains(o.getSkuPdId())).toList();
        deleteDatas(removeDatas);
        return pdInfoAddSkus;
    }

    /**
     * 设置SPU最大流水号
     *
     * @param pdId pdId
     */
    private void updateSpuMaxNum(Long pdId) {
        Integer skuMaxNum = getSkuMaxNum(pdId);
        List<PdInfoSpu> updateSpus = new ArrayList<>();
        PdInfoSpu updateSpu = new PdInfoSpu();
        updateSpu.setSkuNumRecord(skuMaxNum);
        updateSpu.setPdId(pdId);
        updateSpus.add(updateSpu);
        pdInfoSpuMapper.updateSkuNums(updateSpus);
    }

    private void checkSkuData(List<PdSkuUpsertVo> newDatas, List<PdSkuPageVo> oldDatas) {
        if (CollUtil.isNotEmpty(newDatas)) {
            // sku码重复校验
            List<String> codes = newDatas.stream().map(PdSkuUpsertVo::getSkuPdCode).toList();
            Collection<String> duplicateSkuCode = CollUtil.subtract(codes, CollUtil.distinct(codes));
            if (CollUtil.isNotEmpty(duplicateSkuCode)) {
                throw new ServiceException(ProductErrorCode.E59303, String.join(",", duplicateSkuCode));
            }
            //供货商重复校验
            Set<Long> duplicateSupplierIds = newDatas.stream()
                    .map(PdSkuUpsertVo::getSupplierId)
                    .filter(Objects::nonNull) // 过滤null值
                    .collect(Collectors.groupingBy(
                            id -> id, // 分组依据：supplierId本身
                            Collectors.counting() // 统计每个ID的出现次数
                    ))
                    // 2. 筛选出现次数>1的ID，即为重复的ID
                    .entrySet().stream()
                    .filter(entry -> entry.getValue() > 1)
                    .map(java.util.Map.Entry::getKey)
                    .collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(duplicateSupplierIds)) {
                List<String> duplicateSuppliers = newDatas.stream().filter(v -> duplicateSupplierIds.contains(v.getSupplierId()))
                        .map(PdSkuUpsertVo::getSupplierName).distinct().toList();
                throw new ServiceException(ProductErrorCode.E59304, String.join(",", duplicateSuppliers));
            }
        }
        if (CollUtil.isNotEmpty(oldDatas)) {
            // sku被引用校验
            List<Long> checkIds = CollUtil.newArrayList();
            Map<Long, PdSkuUpsertVo> upsertVoMap = newDatas.stream().filter(d -> Objects.nonNull(d.getSkuPdId()))
                    .collect(Collectors.toMap(PdSkuUpsertVo::getSkuPdId, Function.identity()));
            for (PdSkuPageVo old : oldDatas) {
                PdSkuUpsertVo upsertVo = upsertVoMap.get(old.getSkuPdId());
                if (Objects.isNull(upsertVo)) {
                    checkIds.add(old.getSkuPdId());
                    continue;
                }
                if (!Objects.equals(upsertVo.getSupplierId(), old.getSupplierId())) {
                    checkIds.add(old.getSkuPdId());
                }
            }
            if (CollUtil.isNotEmpty(checkIds)) {
                // 被采购订单引用的skuIds
                List<Long> purchaseUsed = baseMapper.skuRelatedPurchases(checkIds);
                if (CollUtil.isNotEmpty(purchaseUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> purchaseUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));
                }
                // 被供应计划引用的skuIds
                List<Long> supplyPlanUsed = baseMapper.skuRelatedSupplyPlans(checkIds);
                if (CollUtil.isNotEmpty(supplyPlanUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> supplyPlanUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));
                }
                // 被委外引用的skuIds
                List<Long> outsourceUsed = baseMapper.skuRelatedOutsources(checkIds);
                if (CollUtil.isNotEmpty(outsourceUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> outsourceUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));
                }
                // 被生产订单引用的skuIds
                List<Long> produceOrderUsed = baseMapper.skuRelatedProduceOrders(checkIds);
                if (CollUtil.isNotEmpty(produceOrderUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> produceOrderUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));

                }
                // 被入库单引用的skuIds
                List<Long> inboundOrderUsed = baseMapper.skuRelatedInboundOrders(checkIds);
                if (CollUtil.isNotEmpty(inboundOrderUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> inboundOrderUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));

                }
                // 被其他入库引用的skuIds
                List<Long> otherInboundUsed = baseMapper.skuRelatedOtherInbounds(checkIds);
                if (CollUtil.isNotEmpty(otherInboundUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> otherInboundUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));

                }
                // 被库存引用的skuIds
                List<Long> invUsed = wmsInvRemoteQueryService.skuRelatedInvs(checkIds);
                if (CollUtil.isNotEmpty(invUsed)) {
                    throw new ServiceException(ProductErrorCode.E59305,
                            String.join(",",
                                    oldDatas.stream().filter(v -> invUsed.contains(v.getSkuPdId())).map(PdSkuPageVo::getSkuPdCode).toList()));
                }
            }
        }
    }

    private void deleteDatas(List<PdSkuPageVo> removeDatas) {
        // 存在需要操作的数据
        if (CollUtil.isNotEmpty(removeDatas)) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    removeDatas.stream().map(PdSkuPageVo::getSkuPdId).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                removeBatchByIds(removeIds);
                // 指导价、包装单位删除
                pdPriceSkuService.remove(new LambdaQueryWrapper<PdPriceSku>().in(PdPriceSku::getSkuPdId, removeIds));
                pdPackageService.remove(new LambdaQueryWrapper<PdPackage>().in(PdPackage::getPdId, removeIds)
                        .eq(PdPackage::getRelatedType, PdSpuSkuEnum.SKU.getType()));
                sysFileService.deleteFileByObjIds(removeIds);
            }
        }
    }

    public List<PdSkuRespVo> getSkuInfoByPdIds(List<Long> pdIds) {
        return baseMapper.getSkuInfoByPdIds(pdIds);
    }

    public List<PdSkuPageVo> getSkuInfoBySkuIds(List<Long> skuPdIds) {
        return baseMapper.getSkuInfoBySkuIds(skuPdIds);
    }

    public Integer getSkuMaxNum(Long pdId) {
        String skuMaxCode = baseMapper.getSkuMaxCode(pdId);
        if (CharSequenceUtil.isBlank(skuMaxCode)) {
            return NumberConstants.ZERO;
        }
        String code = skuMaxCode.substring(skuMaxCode.length() - NumberConstants.TWO);
        return Integer.parseInt(code);
    }

    /**
     * 根据pdId集合 获取默认的sku信息(历史数据无sku信息 需要获取 产品编码+01 的产品编码)
     *
     * @param pdIds 产品id集合
     * @return sku信息
     */
    public List<PdInfoSku> getDefaultSkuInfoByPdIds(List<Long> pdIds) {
        return baseMapper.getDefaultSkuInfoByPdIds(pdIds);
    }

    /**
     * 校验skuId是否被引用
     *
     * @param skuPdIds skuId集合
     */
    public void checkSkuPdIdQuote(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return;
        }
        // 提前构建 skuId 与产品编码的映射，供各引用分支拼接提示文案
        Map<Long, String> pdCodeMap = buildPdCodeMapBySkuPdIds(skuPdIds);
        // sku是否被库存引用
        List<Long> relatedInvs = wmsInvRemoteQueryService.skuRelatedInvs(skuPdIds);
        if (CollUtil.isNotEmpty(relatedInvs)) {
            throw new ServiceException(ProductErrorCode.BASE_ORDER_USED,
                    PdCodeUtil.joinPdCodes(pdCodeMap, relatedInvs));
        }
        // sku是否被采购引用
        List<Long> relatedPurchases = baseMapper.skuRelatedPurchases(skuPdIds);
        if (CollUtil.isNotEmpty(relatedPurchases)) {
            throw new ServiceException(ProductErrorCode.BASE_ORDER_USED,
                    PdCodeUtil.joinPdCodes(pdCodeMap, relatedPurchases));
        }
        // sku是否被销售引用
        List<Long> relatedSupplyPlans = baseMapper.skuRelatedSupplyPlans(skuPdIds);
        if (CollUtil.isNotEmpty(relatedSupplyPlans)) {
            throw new ServiceException(ProductErrorCode.BASE_ORDER_USED,
                    PdCodeUtil.joinPdCodes(pdCodeMap, relatedSupplyPlans));
        }
    }

    /**
     * 构建 skuId 与产品编码的映射，校验SQL返回的是sku维度，提示文案展示的是产品编码
     *
     * @param skuPdIds skuId集合
     * @return skuId与产品编码
     */
    private Map<Long, String> buildPdCodeMapBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Map.of();
        }
        return baseMapper.selectPdCodeBySkuPdIds(skuPdIds).stream()
                .filter(item -> ObjectUtil.isNotNull(item.getPdCode()))
                .collect(Collectors.toMap(PdSkuPdCodeVo::getSkuPdId, PdSkuPdCodeVo::getPdCode,
                        (left, right) -> left));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> initSkuCode() {
        log.info("===================init sku code...====================");
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuMapper.queryAll();
        if (CollUtil.isEmpty(pdInfoSpus)) {
            log.info("empty product data ...");
            return BaseResult.ofSuccess();
        }
        log.info("product data size::{}", pdInfoSpus.size());
        List<Long> pdIds = pdInfoSpus.stream().map(PdInfoSpu::getPdId).toList();
        List<PdInfoSku> skuList = baseMapper.queryAllByPdIds(pdIds);
        log.info("product sku data size::{}", skuList.size());
        if (CollUtil.isEmpty(skuList)) {
            log.info("empty product sku data ...");
            return BaseResult.ofSuccess();
        }
        List<PdInfoSpu> updateSpus = new ArrayList<>();
        List<PdInfoSku> updateSkus = new ArrayList<>();
        List<Long> delIds = new ArrayList<>();
        Map<Long, List<PdInfoSku>> skuMap = skuList.stream().collect(Collectors.groupingBy(PdInfoSku::getPdId));
        log.info("handler product sku data ...");
        for (PdInfoSpu pdInfoSpu : pdInfoSpus) {
            List<PdInfoSku> skus = skuMap.get(pdInfoSpu.getPdId());
            if (CollUtil.isEmpty(skus)) {
                continue;
            }
            List<PdInfoSku> infoSkus = skus.stream().filter(s -> CharSequenceUtil.isBlank(s.getSkuPdCode())).toList();
            if (CollUtil.isEmpty(infoSkus)) {
                continue;
            }
            List<PdInfoSku> mainSkus = skus.stream().filter(s -> CharSequenceUtil.isNotBlank(s.getSkuPdCode())).toList();
            Set<Long> supplierIds = mainSkus.stream().map(PdInfoSku::getSupplierId).collect(Collectors.toSet());
            Integer skuNumRecord = pdInfoSpu.getSkuNumRecord();
            if (ObjectUtil.isNull(skuNumRecord)) {
                pdInfoSpu.setSkuNumRecord(0);
            }
            AtomicInteger num = new AtomicInteger(pdInfoSpu.getSkuNumRecord());
            infoSkus.forEach(s -> {
                if (CollUtil.contains(supplierIds, s.getSupplierId())) {
                    delIds.add(s.getSkuPdId());
                    return;
                }
                s.setSkuPdCode(pdInfoSpu.getPdCode() + "-" + String.format("%02d", num.incrementAndGet()));
                updateSkus.add(s);
                supplierIds.add(s.getSupplierId());
            });
            pdInfoSpu.setSkuNumRecord(num.get());
            updateSpus.add(pdInfoSpu);
        }
        if (CollUtil.isNotEmpty(updateSpus)) {
            log.info("update product sku nums size :: {}", updateSpus.size());
            pdInfoSpuMapper.updateSkuNums(updateSpus);
        }
        if (CollUtil.isNotEmpty(updateSkus)) {
            log.info("update product sku code  size :: {}", updateSkus.size());
            baseMapper.updateSkuCodes(updateSkus);
        }
        if (CollUtil.isNotEmpty(delIds)) {
            log.info("delete product sku size :: {}", delIds.size());
            baseMapper.deleteIgnoreTenantId(delIds);
        }
        log.info("===================init sku code end====================");
        return BaseResult.ofSuccess();
    }

    /**
     * 根据skuId集合查询商品对应的所有sku信息
     *
     * @param skuPdIds skuId集合
     * @return sku信息
     */
    public List<PdInfoSku> selectAllSkuBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectAllSkuBySkuPdIds(skuPdIds);
    }

    /**
     * 根据pdCode集合 获取默认的产品信息
     *
     * @param pdSkuCodeList 产品编码集合
     * @param orgId         组织id
     * @return 产品信息
     */
    public List<PdInfoSku> selectByPdSkuCodeList(List<String> pdSkuCodeList, Long orgId) {
        return baseMapper.selectByPdCodeList(pdSkuCodeList, orgId);
    }

    /**
     * 通过pdId和supplierId查询sku列表
     *
     * @param pdSupplier 筛选条件
     * @return 查询结果
     */
    public List<PdSkuPageVo> listPdSupplierList(PdSupplierReqVo pdSupplier) {

        List<PdSkuPageVo> pdSkuList = baseMapper.getPdSkuList(pdSupplier);
        if (CollUtil.isEmpty(pdSkuList)) {
            return new ArrayList<>();
        }
        Map<Long, List<BizFileResp>> fullFileMapByObjId = fileRelatedSearchService.getFullFileMapByObjId(pdSkuList
                .stream().map(PdSkuPageVo::getSkuPdId).toList(), FileObjTypeEnum.PRODUCT_SKU_FILE.getObjType());
        pdSkuList.forEach(sku -> sku.setFileResp(fullFileMapByObjId.get(sku.getSkuPdId())));
        return pdSkuList;
    }

    /**
     * 回填SKU子表数据（指导价、包装信息）
     * 单个SKU编辑、删除等场景会模拟前端整把提交全部SKU，数据库查询结果不含子表数据，
     * 若不回填，updateBatch 会把未提交SKU的包装与指导价当作被清空处理
     *
     * @param skuUpsertVos 待回填的SKU集合，按skuPdId批量查询子表后填充
     */
    public void fillSkuSubTableData(List<PdSkuUpsertVo> skuUpsertVos) {
        if (CollUtil.isEmpty(skuUpsertVos)) {
            return;
        }
        List<Long> skuPdIds = skuUpsertVos.stream()
                .map(PdSkuUpsertVo::getSkuPdId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(skuPdIds)) {
            return;
        }
        // 批量查询指导价与包装信息，避免循环内逐条访问数据库
        Map<Long, List<PdPriceSku>> priceMap = pdPriceSkuService.getPdPriceListBySkuPdIds(skuPdIds)
                .stream().collect(Collectors.groupingBy(PdPriceSku::getSkuPdId));
        Map<Long, List<PdPackage>> packageMap = pdPackageService.getPackageByPdIds(skuPdIds, PdSpuSkuEnum.SKU.getType())
                .stream().collect(Collectors.groupingBy(PdPackage::getPdId));
        skuUpsertVos.forEach(vo -> {
            if (Objects.nonNull(vo.getSkuPdId())) {
                vo.setPriceList(priceMap.get(vo.getSkuPdId()));
                vo.setPackageInfos(packageMap.get(vo.getSkuPdId()));
            }
        });
    }

    /**
     * 电商订单按产品批量查询SKU
     *
     * @param pdIds 产品id集合
     * @return SKU列表
     */
    public List<PdSkuPageVo> listEcommerceSkuList(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getEcommerceSkuList(pdIds);
    }


    /**
     * 供应商新增指导价
     *
     * @param priceReqVo 产品供应商指导价信息
     */
    public void saveSkuPrice(PdSupplierPriceReqVo priceReqVo) {
        pdPriceSkuService.updateBatch(priceReqVo.getSkuPdId(), priceReqVo.getPriceList());
    }

    /**
     * 查询skuId集合对应的产品信息
     *
     * @param skuPdIdList skuId集合
     * @return 产品信息
     */
    public List<PdBomProductInfoRespVo> selectBomSkuIdByPdId(Collection<Long> skuPdIdList) {
        if (CollUtil.isEmpty(skuPdIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectBomSkuIdByPdId(skuPdIdList);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateBatchSupplierNameBySupplierId(Long supplierId, String supplierName) {
        if (ObjectUtil.isNull(supplierId) || CharSequenceUtil.isBlank(supplierName)) {
            return;
        }
        update(new LambdaUpdateWrapper<PdInfoSku>()
                .set(PdInfoSku::getSupplierName, supplierName)
                .in(PdInfoSku::getSupplierId, supplierId));
    }

    public BaseResult<List<ProductPackageVo>> getProductPackageById(Long skuPdId) {
        List<ProductPackageVo> packageListByPdId = pdPackageService.getPackageVosByPdId(skuPdId, PdSpuSkuEnum.SKU);
        return BaseResult.ofSuccess(packageListByPdId);
    }

    public Page<PdSkuPageVo> querySkuInfoByPdId(Long pdId, Long orgId, String keyword, Integer pageNum, Integer pageSize) {
        return baseMapper.querySkuInfoByPdId(pdId, orgId, keyword, new Page<>(pageNum, pageSize), new PermissionParamVo());
    }


    public List<PdInfoSku> getSkuInfosByPdIds(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        return list(new LambdaQueryWrapper<PdInfoSku>().in(PdInfoSku::getPdId, pdIds));
    }


    public List<PdInfoSku> getEnableSkuInfosByPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Lists.newArrayList();
        }
        return list(new LambdaQueryWrapper<PdInfoSku>()
                .in(PdInfoSku::getSkuPdId, skuPdIds)
                .eq(PdInfoSku::getIsEnabled, EnableDisableEnum.ENABLE.getValue()));
    }

    public List<PdInfoSku> getSkuInfosBySkuIds(List<Long> skuIds) {
        if (CollUtil.isEmpty(skuIds)) {
            return Lists.newArrayList();
        }
        return list(new LambdaQueryWrapper<PdInfoSku>().in(PdInfoSku::getSkuPdId, skuIds));
    }

    /**
     * 根据sku获取sku的信息
     *
     * @param skuPdIds skuPdId id集合
     * @return skuPdId信息
     */
    public BaseResult<List<PdInfoSku>> getPdInfoSkuList(List<Long> skuPdIds) {
        return BaseResult.ofSuccess(getPdInfoSkuDataList(skuPdIds));
    }

    /**
     * 根据skuPdId获取sku信息
     *
     * @param skuPdIds skuPdId集合
     * @return skuPdId信息
     */
    private List<PdInfoSku> getPdInfoSkuDataList(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<PdInfoSku> wrapper = new LambdaQueryWrapper<PdInfoSku>()
                .in(PdInfoSku::getSkuPdId, skuPdIds)
                .select(PdInfoSku::getSkuPdId, PdInfoSku::getIsEnabled, PdInfoSku::getSkuPdCode);
        return list(wrapper);
    }
}
