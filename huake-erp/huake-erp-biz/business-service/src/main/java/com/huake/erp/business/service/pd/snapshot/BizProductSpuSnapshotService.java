package com.huake.erp.business.service.pd.snapshot;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductSkuSnapshotMapper;
import com.huake.erp.business.dao.BizProductSpuSnapshotMapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 产品spu表快照表 服务实现类
 *
 * @author xiaokang
 * @since 2025-04-21
 */

@Service
@Slf4j
public class BizProductSpuSnapshotService extends ServiceImpl<BizProductSpuSnapshotMapper, BizProductSpuSnapshot> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private BizProductSkuSnapshotMapper productSkuSnapshotMapper;

    /**
     * 根据快照ID查询相关的SPU+SKU快照信息
     *
     * @param snapshotIds 订单ID
     * @return SPU+SKU快照信息列表
     */
    public List<BizProductSpuSnapshot> querySpuSnapshotByIds(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return CollUtil.newArrayList();
        }
        List<BizProductSpuSnapshot> spuSnapshots = baseMapper.querySpuSnapshotByIds(snapshotIds);
        // 设置主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(spuSnapshots, BizProductSpuSnapshot::getPdId, "pdMainPath");
        return spuSnapshots;
    }

    /**
     * 根据快照ID查询产品状态校验所需字段
     *
     * @param snapshotIds 快照id集合
     * @return SPU快照列表
     */
    public List<BizProductSpuSnapshot> queryPdIdBySpuSnapshotIds(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return CollUtil.newArrayList();
        }
        return list(new LambdaQueryWrapper<BizProductSpuSnapshot>()
                .select(BizProductSpuSnapshot::getSpuSnapshotId, BizProductSpuSnapshot::getPdId)
                .in(BizProductSpuSnapshot::getSpuSnapshotId, snapshotIds));
    }


    /**
     * 生成订单spu快照信息 仅含SPU 不包含sku信息 (适用于销售订单、报价单等场景)
     *
     * @param spuSnapshots 生成SPU快照信息参数
     * @return SPU快照信息列表
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizProductSpuSnapshot> generateSnapshotWithSpu(List<BizProductSpuSnapshot> spuSnapshots, Long orderId, Integer orderType) {
        log.info("generateSnapshotWithSpu orderId = {} orderType = {} param = {}", orderId, orderType, JSONUtil.toJsonStr(spuSnapshots));
        Date now = new Date();
        SecurityUserInfo user = SecurityUtil.getUser();
        spuSnapshots.forEach(spuSnapshot -> {
            spuSnapshot.setOrgId(user.getOrgId());
            spuSnapshot.setTenantId(user.getTenantId());
            spuSnapshot.setSnapshotOrderId(orderId);
            spuSnapshot.setSnapshotOrderType(orderType);
            spuSnapshot.setCreateTime(now);
        });
        // 保存
        super.saveBatch(spuSnapshots);
        return spuSnapshots;
    }

    /**
     * 生成订单sku快照信息 仅含SKU信息 (适用于销售订单、报价单等场景)
     *
     * @param skuSnapshots 生成SKU快照信息参数
     * @return SKU快照信息列表
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizProductSkuSnapshot> generateSnapshotWithSku(List<BizProductSkuSnapshot> skuSnapshots) {
        log.info("generateSnapshotWithSku  param = {}", JSONUtil.toJsonStr(skuSnapshots));
        if (CollUtil.isEmpty(skuSnapshots)) {
            return skuSnapshots;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        skuSnapshots.forEach(skuSnapshot -> {
            skuSnapshot.setOrgId(user.getOrgId());
            skuSnapshot.setTenantId(user.getTenantId());
        });
        // 再保存
        productSkuSnapshotMapper.insertBatchSomeColumn(skuSnapshots);
        return skuSnapshots;
    }

    /**
     * 生成订单spu+sku快照信息 (适用于新增采购订单等场景)
     *
     * @param spuSnapshots 生成SPU快照信息参数
     * @param skuSnapshots 生成SKU快照信息参数
     * @param orderId      订单ID
     * @param orderType    订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateSnapshotWithAll(List<BizProductSpuSnapshot> spuSnapshots, List<BizProductSkuSnapshot> skuSnapshots,
                                        Long orderId, Integer orderType) {
        generateSnapshotWithSpu(spuSnapshots, orderId, orderType);
        generateSnapshotWithSku(skuSnapshots);
    }


    /**
     * 删除产品SPU+SKU快照信息
     *
     * @param idList 单据集合ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByOrderIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return;
        }
        productSkuSnapshotMapper.deleteByOrderIds(idList);
        baseMapper.deleteByOrderIds(idList);
    }


    /**
     * 删除产品SPU+SKU快照信息
     *
     * @param snapshotSpuIds 单据集合ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteSnapshotByIds(List<Long> snapshotSpuIds, List<Long> snapshotSkuIds) {
        if (CollUtil.isNotEmpty(snapshotSpuIds)) {
            baseMapper.deleteByIds(snapshotSpuIds);
        }
        if (CollUtil.isNotEmpty(snapshotSkuIds)) {
            snapshotSkuIds.forEach(e -> productSkuSnapshotMapper.deleteById(e));
        }
    }


    /**
     * 删除产品SPU+SKU快照信息
     *
     * @param idList 单据集合ID
     */
    public void deleteBySnapshotIdsAndType(List<Long> idList, Integer orderType) {
        if (CollUtil.isEmpty(idList) || Objects.isNull(orderType)) {
            return;
        }
        LambdaUpdateWrapper<BizProductSpuSnapshot> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(BizProductSpuSnapshot::getSnapshotOrderType, orderType);
        updateWrapper.in(BizProductSpuSnapshot::getSpuSnapshotId, idList);
        baseMapper.delete(updateWrapper);
    }

    public void deleteByIds(List<Long> spuSnapshotIds) {
        if (CollUtil.isEmpty(spuSnapshotIds)) {
            return;
        }
        baseMapper.deleteBySpuIds(spuSnapshotIds);
    }

    public void deleteBySkuIds(List<Long> skuSnapshotIds) {
        if (CollUtil.isEmpty(skuSnapshotIds)) {
            return;
        }
        productSkuSnapshotMapper.deleteByIds(skuSnapshotIds);
    }

}
