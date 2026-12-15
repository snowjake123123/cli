package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.dao.PdBomAuxiliaryMapper;
import com.huake.erp.product.entity.PdBomAuxiliary;
import com.huake.erp.product.vo.resp.PdBomAuxiliaryDetailRespVo;
import com.huake.erp.product.vo.resp.PdBomAuxiliaryExternalRespVo;
import com.huake.erp.product.vo.resp.PdBomMaterialPageVo;
import com.huake.erp.product.vo.resp.PdBomPageVo;
import com.huake.erp.product.vo.resp.PdBomProductInfoRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.service.inv.WmsInvCommonService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * bom 辅料表 服务实现类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Service
public class PdBomAuxiliaryService extends ServiceImpl<PdBomAuxiliaryMapper, PdBomAuxiliary> {

    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private WmsInvCommonService wmsInvCommonService;


    /**
     * 根据bomIdList查询
     *
     * @param bomIdList BOM清单id集合
     * @return bom物料集合
     */
    public List<PdBomAuxiliary> selectBatchIds(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PdBomAuxiliary> queryWrapper = new LambdaQueryWrapper<PdBomAuxiliary>()
                .in(PdBomAuxiliary::getBomId, bomIdList);
        return list(queryWrapper);
    }

    /**
     * 批量保存
     *
     * @param bomId         bomId
     * @param auxiliaryList 辅料列表
     * @param user
     */
    public void insertBatch(Long bomId, List<PdBomAuxiliary> auxiliaryList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(auxiliaryList)) {
            return;
        }

        for (PdBomAuxiliary pdBomAuxiliary : auxiliaryList) {
            pdBomAuxiliary.setBomId(bomId);
            pdBomAuxiliary.setCreateBy(user.getUserId());
            pdBomAuxiliary.setCreateTime(new Date());
            pdBomAuxiliary.setAuxiliaryId(IdWorker.getId());
        }
        baseMapper.insertBatchSomeColumn(auxiliaryList);
    }

    /**
     * 批量修改
     *
     * @param bomId
     * @param auxiliaryList 辅料列表
     * @param user          当前操作用户
     */
    public void editBatch(Long bomId, List<PdBomAuxiliary> auxiliaryList, SecurityUserInfo user) {
        // 删除旧数据
        deleteBatchByBomId(Collections.singletonList(bomId));
        // 插入新数据
        insertBatch(bomId, auxiliaryList, user);
    }

    /**
     * 批量删除
     *
     * @param bomIdList BomId
     */
    public void deleteBatchByBomId(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return;
        }
        LambdaQueryWrapper<PdBomAuxiliary> queryWrapper = new LambdaQueryWrapper<PdBomAuxiliary>()
                .in(PdBomAuxiliary::getBomId, bomIdList);
        remove(queryWrapper);
    }

    /**
     * 获取BomId下的辅料信息
     *
     * @param bomId bom清单Id
     * @return 辅料信息
     */
    public List<PdBomAuxiliaryDetailRespVo> listAuxiliaryDetailByBomId(Long bomId) {
        List<PdBomAuxiliary> pdBomAuxiliaries = selectBatchIds(Collections.singletonList(bomId));
        List<PdBomAuxiliaryDetailRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(pdBomAuxiliaries)) {
            return result;
        }

        // 获取产品信息
        List<Long> skuPdIdList = pdBomAuxiliaries.stream().map(PdBomAuxiliary::getSkuPdId).toList();
        List<PdBomProductInfoRespVo> productInfoRespVos = pdInfoSkuService.selectBomSkuIdByPdId(skuPdIdList);
        if (CollUtil.isEmpty(productInfoRespVos)) {
            return result;
        }

        // 数据组装
        Map<Long, PdBomProductInfoRespVo> skuIdMap = productInfoRespVos.stream().collect(Collectors.toMap(PdBomProductInfoRespVo::getSkuPdId, Function.identity()));

        for (PdBomAuxiliary pdBomAuxiliary : pdBomAuxiliaries) {
            PdBomAuxiliaryDetailRespVo auxiliaryDetailRespVo = new PdBomAuxiliaryDetailRespVo();

            BeanUtil.copyProperties(pdBomAuxiliary, auxiliaryDetailRespVo);

            PdBomProductInfoRespVo pdBomProductInfoRespVo = skuIdMap.get(pdBomAuxiliary.getSkuPdId());
            if (Objects.isNull(pdBomProductInfoRespVo)) {
                continue;
            }
            auxiliaryDetailRespVo.setMaterialCode(pdBomProductInfoRespVo.getPdCode());
            auxiliaryDetailRespVo.setMaterialSkuCode(pdBomProductInfoRespVo.getSkuPdCode());
            auxiliaryDetailRespVo.setMaterialName(pdBomProductInfoRespVo.getPdCnName());
            auxiliaryDetailRespVo.setMaterialModel(pdBomProductInfoRespVo.getPdCnModel());
            auxiliaryDetailRespVo.setMaterialSpecs(pdBomProductInfoRespVo.getSpecsCnName());
            auxiliaryDetailRespVo.setSupplierName(pdBomProductInfoRespVo.getSupplierName());
            auxiliaryDetailRespVo.setMaterialUnitName(pdBomProductInfoRespVo.getMeterUnitName());
            result.add(auxiliaryDetailRespVo);
        }

        // 设置产品主图
        List<Long> pdIdList = result.stream().map(PdBomAuxiliaryDetailRespVo::getPdId).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIdList);
        for (PdBomAuxiliaryDetailRespVo r : result) {
            r.setMainImg(pdImgAlbumRelationMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
        }
        return result;
    }

    /**
     * 设置分页BOM物料结果
     *
     * @param records 返回的数据
     */
    public void setPageResult(List<PdBomPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> bomIdList = records.stream().map(PdBomPageVo::getBomId).toList();
        List<PdBomAuxiliary> pdBomList = selectBatchIds(bomIdList);
        List<Long> skuPdIdList = pdBomList.stream().map(PdBomAuxiliary::getSkuPdId).distinct().toList();
        // 获取产品信息
        List<PdBomProductInfoRespVo> productInfo = pdInfoSkuService.selectBomSkuIdByPdId(skuPdIdList);
        Map<Long, PdBomProductInfoRespVo> productMap = productInfo.stream().collect(Collectors.toMap(PdBomProductInfoRespVo::getSkuPdId, Function.identity()));

        // 设置BOM物料信息
        Map<Long, List<Long>> bomSkuMap = pdBomList.stream().collect(Collectors.groupingBy(PdBomAuxiliary::getBomId, Collectors.mapping(PdBomAuxiliary::getSkuPdId, Collectors.toList())));
        Map<Long, List<PdBomAuxiliary>> bomAuxiliaryMap = pdBomList.stream().collect(Collectors.groupingBy(PdBomAuxiliary::getBomId));
        for (PdBomPageVo r : records) {
            List<Long> skuPdIds = bomSkuMap.get(r.getBomId());
            if (CollUtil.isEmpty(skuPdIds)) {
                continue;
            }
            List<PdBomAuxiliary> pdBomAuxiliaries = bomAuxiliaryMap.get(r.getBomId());
            Map<Long, PdBomAuxiliary> auxiliaryMap = pdBomAuxiliaries.stream().collect(Collectors.toMap(PdBomAuxiliary::getSkuPdId, Function.identity()));
            List<PdBomMaterialPageVo> materialList = new ArrayList<>();
            for (Long skuPdId : skuPdIds) {
                PdBomProductInfoRespVo pdBomProductInfoRespVo = productMap.get(skuPdId);
                if (Objects.isNull(pdBomProductInfoRespVo)) {
                    continue;
                }
                PdBomAuxiliary pdBomAuxiliary = auxiliaryMap.get(skuPdId);
                PdBomMaterialPageVo material = new PdBomMaterialPageVo();
                material.setMaterialCode(pdBomProductInfoRespVo.getPdCode());
                material.setMaterialName(pdBomProductInfoRespVo.getPdCnName());
                material.setMaterialModel(pdBomProductInfoRespVo.getPdCnModel());
                material.setUsage(pdBomAuxiliary.getUsage());
                material.setMaterialUnitName(pdBomProductInfoRespVo.getMeterUnitName());
                materialList.add(material);
            }
            r.setMaterialList(materialList);
        }

    }

    /**
     * 生产任务单获取BomId下的辅料信息
     *
     * @param bomId bom清单Id
     * @return 辅料信息
     */
    public BaseResult<List<PdBomAuxiliaryExternalRespVo>> listAuxiliaryExternalByBomId(Long bomId) {
        List<PdBomAuxiliaryExternalRespVo> pdBomAuxiliaryExternalRespVos = baseMapper.listAuxiliaryExternalByBomId(bomId);
        // 设置可用库存
        wmsInvCommonService.setAvailableStock(pdBomAuxiliaryExternalRespVos, PdBomAuxiliaryExternalRespVo::getSkuPdId,
                PdBomAuxiliaryExternalRespVo::setAvailableStock);
        // 设置可用库存
        wmsInvCommonService.setEntryUnitPrice(pdBomAuxiliaryExternalRespVos, PdBomAuxiliaryExternalRespVo::getSkuPdId,
                PdBomAuxiliaryExternalRespVo::setEntryUnitPrice);
        return BaseResult.ofSuccess(pdBomAuxiliaryExternalRespVos);
    }
}
