package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外拣配单-产品信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Service
public class PmOutsourcingOutboundMaterialService extends ServiceImpl<PmOutsourcingOutboundMaterialMapper, PmOutsourcingOutboundMaterial> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PmOutsourcingPackingMaterialService pmOutsourcingPackingMaterialService;

    /**
     * 根据委外出库单ID查询委外拣配单-产品信息
     *
     * @param outboundId 委外出库单id
     * @return 委外拣配单-产品信息
     */
    public List<PmOutsourcingOutboundMaterial> selectByOutboundId(Long outboundId) {
        List<PmOutsourcingOutboundMaterial> pmOutsourcingOutboundMaterials = baseMapper.selectByOutboundId(outboundId);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(pmOutsourcingOutboundMaterials, PmOutsourcingOutboundMaterial::getPdId, "pdMainPath");
        return pmOutsourcingOutboundMaterials;
    }

    /**
     * 根据委外订单ID查询委外拣配单-产品信息
     *
     * @param sourceOrderId 委外订单ID
     * @return 委外拣配单-产品信息
     */
    public List<PmOutsourcingOutboundMaterial> getMaterialByPackage(Long sourceOrderId) {
        List<PmOutsourcingOutboundMaterial> result = Lists.newArrayList();
        List<PmOutsourcingPackingMaterial> packingMaterials = pmOutsourcingPackingMaterialService.getPackingMaterials(sourceOrderId);
        for (PmOutsourcingPackingMaterial packingMaterial : packingMaterials) {
            PmOutsourcingOutboundMaterial pmOutsourcingOutboundMaterial = new PmOutsourcingOutboundMaterial();
            BeanUtil.copyProperties(packingMaterial, pmOutsourcingOutboundMaterial);
            result.add(pmOutsourcingOutboundMaterial);
        }
        return result;
    }

    /**
     * 批量插入委外拣配单-产品信息
     *
     * @param materialList 委外拣配单-产品信息
     */
    public void insertBatch(List<PmOutsourcingOutboundMaterial> materialList) {
        if (CollUtil.isEmpty(materialList)) {
            return;
        }
        baseMapper.insertBatchSomeColumn(materialList);
    }

    /**
     * 根据委外出库单ID删除委外拣配单-产品信息
     */
    public void deleteByOutboundId(Long outboundId) {
        LambdaQueryWrapper<PmOutsourcingOutboundMaterial> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutboundMaterial>()
                .eq(PmOutsourcingOutboundMaterial::getOutboundId, outboundId);
        remove(queryWrapper);
    }

    /**
     * 批量更新成本结转结果，只修改成本相关列。
     *
     * @param updates 成本更新行
     * @return 是否全部更新成功
     */
    public boolean updateCostBatch(List<PmOutsourcingOutboundMaterial> updates) {
        return !updates.isEmpty() && baseMapper.updateCostBatch(updates) == updates.size();
    }
}
