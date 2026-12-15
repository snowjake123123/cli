package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.product.dao.PdBomProductMapper;
import com.huake.erp.product.entity.PdBomProduct;
import com.huake.erp.product.vo.resp.PdBomPageVo;
import com.huake.erp.product.vo.resp.PdBomProductDetailRespVo;
import com.huake.erp.product.vo.resp.PdBomProductInfoRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * bom 产品表 服务实现类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Service
public class PdBomProductService extends ServiceImpl<PdBomProductMapper, PdBomProduct> {

    @Resource
    private PdInfoSkuService pdInfoSkuService;

    /**
     * 根据bomIdList查询
     *
     * @param bomIdList BOM 清单id集合
     * @return bom 产品集合
     */
    public List<PdBomProduct> selectByBomIds(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PdBomProduct> queryWrapper = new LambdaQueryWrapper<PdBomProduct>()
                .in(PdBomProduct::getBomId, bomIdList);
        return list(queryWrapper);
    }

    /**
     * 新增bom产品信息
     *
     * @param bomId   bomId
     * @param product bom产品信息
     * @param user
     */
    public void insert(Long bomId, PdBomProduct product, SecurityUserInfo user) {
        if (Objects.isNull(product)) {
            return;
        }
        product.setBomId(bomId);
        product.setCreateBy(user.getUserId());
        product.setCreateTime(new Date());
        save(product);
    }

    /**
     * 修改bom产品信息
     *
     * @param bomId   bomId
     * @param product bom产品信息
     * @param user    当前操作人id
     */
    public void edit(Long bomId, PdBomProduct product, SecurityUserInfo user) {
        // 删除旧数据
        deleteBatchByBomId(Collections.singletonList(bomId));

        // 新增新数据
        insert(bomId, product, user);
    }

    /**
     * 批量删除bom产品信息
     *
     * @param bomIdList bomIdList
     */
    public void deleteBatchByBomId(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return;
        }

        LambdaQueryWrapper<PdBomProduct> queryWrapper = new LambdaQueryWrapper<PdBomProduct>()
                .in(PdBomProduct::getBomId, bomIdList);
        remove(queryWrapper);
    }

    /**
     * 根据bomId查询bom产品信息
     *
     * @param bomId bomId
     */
    public PdBomProductDetailRespVo detailByBomId(Long bomId) {
        PdBomProductDetailRespVo detailRespVo = new PdBomProductDetailRespVo();

        List<PdBomProduct> pdBomProducts = selectByBomIds(Collections.singletonList(bomId));
        if (CollUtil.isEmpty(pdBomProducts)) {
            return null;
        }
        PdBomProduct pdBomProduct = pdBomProducts.get(0);
        BeanUtil.copyProperties(pdBomProduct, detailRespVo);
        // 获取产品信息
        List<PdBomProductInfoRespVo> productInfoRespVos = pdInfoSkuService.selectBomSkuIdByPdId(Collections.singleton(pdBomProduct.getSkuPdId()));
        if (CollUtil.isEmpty(productInfoRespVos)) {
            return detailRespVo;
        }
        BeanUtil.copyProperties(productInfoRespVos.get(0), detailRespVo);
        return detailRespVo;
    }

    /**
     * 返回列表集合
     *
     * @param records 返回的数据
     */
    public void setPageResult(List<PdBomPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 查询产品信息
        List<Long> bomIdList = records.stream().map(PdBomPageVo::getBomId).toList();
        List<PdBomProduct> pdBomProductList = selectByBomIds(bomIdList);
        List<Long> skuPdIdList = pdBomProductList.stream().map(PdBomProduct::getSkuPdId).distinct().toList();
        // 获取产品信息
        List<PdBomProductInfoRespVo> productInfo = pdInfoSkuService.selectBomSkuIdByPdId(skuPdIdList);
        Map<Long, PdBomProductInfoRespVo> productMap = productInfo.stream().collect(Collectors.toMap(PdBomProductInfoRespVo::getSkuPdId, Function.identity()));
        // 设置BOM产品信息
        Map<Long, Long> spuIdMap = pdBomProductList.stream().collect(Collectors.toMap(PdBomProduct::getBomId, PdBomProduct::getSkuPdId));
        for (PdBomPageVo r : records) {
            Long skuPdId = spuIdMap.get(r.getBomId());
            PdBomProductInfoRespVo pdBomProductInfoRespVo = productMap.get(skuPdId);
            if (Objects.isNull(pdBomProductInfoRespVo)) {
                continue;
            }
            r.setPdCode(pdBomProductInfoRespVo.getPdCode());
            r.setSkuPdCode(pdBomProductInfoRespVo.getSkuPdCode());
            r.setPdCnName(pdBomProductInfoRespVo.getPdCnName());
            r.setPdCnModel(pdBomProductInfoRespVo.getPdCnModel());
        }
    }
}
