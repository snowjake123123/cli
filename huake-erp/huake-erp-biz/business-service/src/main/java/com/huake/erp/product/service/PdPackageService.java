package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.product.dao.PdPackageMapper;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.vo.resp.ProductPackageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 产品包装信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Service
@Slf4j
public class PdPackageService extends ServiceImpl<PdPackageMapper, PdPackage> {

    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;

    /**
     * 新增产品包装信息
     *
     * @param pdId  产品id
     * @param packs 产品包装信息
     */
    public void insert(Long pdId, List<PdPackage> packs, Integer relatedType) {
        if (Objects.isNull(packs)) {
            return;
        }
        for (PdPackage pack : packs) {
            pack.setPackageId(IdWorker.getId());
            pack.setPdId(pdId);
            pack.setRelatedType(relatedType);
        }
        saveBatch(packs);
    }

    /**
     * 更新产品包装信息
     *
     * @param pdId 产品id
     * @param
     */
    @Transactional(rollbackFor = Exception.class)
    public void edit(Long pdId, List<PdPackage> newPacks, Integer relatedType) {
        List<PdPackage> oldPdPackages = getPackByPdId(pdId, relatedType);

        List<Long> allPdPackageIds = oldPdPackages.stream().map(PdPackage::getPackageId).toList();
        if (CollUtil.isEmpty(newPacks)) {
            if (CollUtil.isNotEmpty(allPdPackageIds)) {
                baseMapper.deleteByIds(allPdPackageIds);
            }
        } else {
            List<Long> needUpdatePackageIds = newPacks.stream().map(PdPackage::getPackageId).filter(Objects::nonNull).toList();
            List<Long> needDeletePackageIds = CollUtil.subtractToList(allPdPackageIds, needUpdatePackageIds);

            List<PdPackage> updatePdPackages = newPacks.stream().filter(item -> ObjectUtil.isNotNull(item.getPackageId())).toList();
            if (CollUtil.isNotEmpty(updatePdPackages)) {
                updateBatchById(updatePdPackages);
            }

            if (CollUtil.isNotEmpty(needDeletePackageIds)) {
                // 删除历史包装
                baseMapper.deleteByIds(needDeletePackageIds);
            }

            List<PdPackage> newPdPackages = newPacks.stream().filter(item -> Objects.isNull(item.getPackageId())).toList();
            if (CollUtil.isNotEmpty(newPdPackages)) {
                Date date = new Date();
                SecurityUserInfo user = SecurityUtil.getUser();
                for (PdPackage newPack : newPdPackages) {
                    newPack.setPackageId(IdWorker.getId());
                    newPack.setPdId(pdId);
                    newPack.setRelatedType(relatedType);
                    newPack.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                    newPack.setCreateBy(user.getUserId());
                    newPack.setTenantId(user.getTenantId());
                    newPack.setCreateTime(date);
                }
                saveBatch(newPdPackages);
            }
        }

    }

    private void removeHisPack(Long pdId, Integer relatedType) {
        remove(new LambdaQueryWrapper<PdPackage>()
                .eq(PdPackage::getPdId, pdId)
                .eq(PdPackage::getRelatedType, relatedType));
    }

    /**
     * 根据产品信息返回包装新
     *
     * @param pdId 产品id
     * @return 包装数据
     */
    public List<ProductPackageVo> getPackageListByPdId(Long pdId, int relatedType) {
        List<PdPackage> pdPackages = getPackByPdId(pdId, relatedType);
        if (CollUtil.isEmpty(pdPackages)) {
            log.info("包装信息为空,所对应的产品id:{}", pdId);
            return CollUtil.newArrayList();
        }
        List<ProductPackageVo> result = new ArrayList<>();
        for (PdPackage pdPackage : pdPackages) {
            ProductPackageVo productPackageVo = new ProductPackageVo();
            BeanUtil.copyProperties(pdPackage, productPackageVo);
            result.add(productPackageVo);
        }
        return result;
    }

    /**
     * 根据spuId/skuId返回此spu与sku的所有包装
     *
     * @param pdId 产品id
     * @return 包装数据
     */
    public List<ProductPackageVo> getPackageVosByPdId(Long pdId, PdSpuSkuEnum relatedTypeEnum) {
        List<PdPackage> allPackages = new ArrayList<>();
        List<PdPackage> pdPackages = getPackByPdId(pdId, relatedTypeEnum.getType());
        List<PdPackage> otherPdPackages = new ArrayList<>();
        List<Long> pdIds = Collections.singletonList(pdId);
        Map<Long, String> pdIdToCodeMap = new HashMap<>();
        if (relatedTypeEnum.equals(PdSpuSkuEnum.SPU)) {
            if (CollUtil.isNotEmpty(pdPackages)) {
                allPackages.addAll(pdPackages);
                PdInfoSpu pdInfoSpu = pdInfoSpuService.getById(pdId);
                pdIdToCodeMap.put(pdId, pdInfoSpu.getPdCode());
            }
            // 查询sku的包装方式
            List<PdInfoSku> skuInfos = pdInfoSkuService.getSkuInfosByPdIds(pdIds);
            if (CollUtil.isNotEmpty(skuInfos)) {
                Map<Long, String> pdInfoSkuMap = skuInfos.stream().collect(Collectors.toMap(PdInfoSku::getSkuPdId, PdInfoSku::getSkuPdCode, (old, newItem) -> old));
                pdIdToCodeMap.putAll(pdInfoSkuMap);
                List<Long> skuIds = skuInfos.stream().map(PdInfoSku::getSkuPdId).collect(Collectors.toList());
                otherPdPackages = getPackageByPdIds(skuIds, PdSpuSkuEnum.SKU.getType());
            }
        } else if (relatedTypeEnum.equals(PdSpuSkuEnum.SKU)) {
            List<PdInfoSku> skuInfos = pdInfoSkuService.getSkuInfosBySkuIds(pdIds);
            if (CollUtil.isEmpty(skuInfos)) {
                return CollUtil.newArrayList();
            }
            if (CollUtil.isNotEmpty(pdPackages)) {
                allPackages.addAll(pdPackages);
                pdIdToCodeMap.put(pdId, skuInfos.get(0).getSkuPdCode());
            }
            List<Long> spuIds = skuInfos.stream().map(PdInfoSku::getPdId).distinct().collect(Collectors.toList());
            // 查询spu的code信息
            List<PdInfoSpu> spuDataList = pdInfoSpuService.getPdInfoSpuDataList(spuIds);
            Map<Long, String> spuIdToCodeMap = spuDataList.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, PdInfoSpu::getPdCode, (old, newItem) -> old));
            pdIdToCodeMap.putAll(spuIdToCodeMap);
            // 查询spu的包装方式
            otherPdPackages = getPackageByPdIds(spuIds, PdSpuSkuEnum.SPU.getType());
        }
        if (CollUtil.isNotEmpty(otherPdPackages)) {
            allPackages.addAll(otherPdPackages);
        }
        if (CollUtil.isEmpty(allPackages)) {
            log.info("包装信息为空,所对应的产品id:{}", pdId);
            return CollUtil.newArrayList();
        }
        List<ProductPackageVo> result = new ArrayList<>();
        for (PdPackage pdPackage : allPackages) {
            ProductPackageVo productPackageVo = new ProductPackageVo();
            BeanUtil.copyProperties(pdPackage, productPackageVo);
            if (pdIdToCodeMap.containsKey(pdPackage.getPdId())) {
                productPackageVo.setCode(pdIdToCodeMap.get(pdPackage.getPdId()));
            }
            result.add(productPackageVo);
        }
        return result;
    }

    /**
     * 根据产品id获取包装信息
     *
     * @param pdId        产品id
     * @param relatedType
     * @return 包装信息
     */
    private List<PdPackage> getPackByPdId(Long pdId, int relatedType) {
        LambdaQueryWrapper<PdPackage> queryWrapper = new LambdaQueryWrapper<PdPackage>()
                .eq(PdPackage::getPdId, pdId)
                .eq(PdPackage::getRelatedType, relatedType);
        return list(queryWrapper);
    }

    public List<PdPackage> getByPdId(Long pdId) {
        return baseMapper.getByPdId(pdId);
    }

    public List<PdPackage> getPackageByPdIds(List<Long> pdIds, int relatedType) {
        LambdaQueryWrapper<PdPackage> queryWrapper = new LambdaQueryWrapper<PdPackage>()
                .in(PdPackage::getPdId, pdIds)
                .eq(PdPackage::getRelatedType, relatedType);
        return list(queryWrapper);
    }

    public Map<Long, List<PdPackage>> getPackageMapBySkuPdIds(List<Long> skuPdIds) {
        List<PdPackage> packageByPdIds = getPackageByPdIds(skuPdIds, 1);
        if (CollUtil.isEmpty(packageByPdIds)) {
            return new HashMap<>();
        }
        return packageByPdIds.stream().collect(Collectors.groupingBy(PdPackage::getPdId));
    }

    public List<PdPackage> getPackageBYPdPackageIds(List<Long> pdpackageIds) {
        if (CollUtil.isEmpty(pdpackageIds)) {
            return CollUtil.newArrayList();
        }
        return list(new LambdaQueryWrapper<PdPackage>()
                .in(PdPackage::getPackageId, pdpackageIds));
    }

    public List<PdPackage> listByPdId(Long id) {
        return list(new LambdaQueryWrapper<PdPackage>()
                .eq(PdPackage::getPdId, id));
    }
}
