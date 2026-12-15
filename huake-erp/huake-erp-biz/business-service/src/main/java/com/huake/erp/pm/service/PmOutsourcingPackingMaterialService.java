package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingPackingMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingMaterialDetailRespVo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Service
public class PmOutsourcingPackingMaterialService extends ServiceImpl<PmOutsourcingPackingMaterialMapper, PmOutsourcingPackingMaterial>
        implements IService<PmOutsourcingPackingMaterial> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public List<PmOutsourcingPackingMaterial> getPackingMaterials(Long packingId) {
        return baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingPackingMaterial>().eq(PmOutsourcingPackingMaterial::getPackingId, packingId));
    }

    public List<PmOutsourcingPackingMaterialDetailRespVo> getPackingMaterialsDetailList(List<Long> orderIds) {
        List<PmOutsourcingPackingMaterialDetailRespVo> materialsDetailList = baseMapper.getPackingMaterialsDetailList(orderIds);
        // 设置产品主图
        List<Long> pdIds = materialsDetailList.stream().map(PmOutsourcingPackingMaterialDetailRespVo::getPdId).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (PmOutsourcingPackingMaterialDetailRespVo packingMaterialDetailRespVo : materialsDetailList) {
            packingMaterialDetailRespVo.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(packingMaterialDetailRespVo.getPdId(), StringUtils.EMPTY));
        }
        return materialsDetailList;
    }

    public void deleteAllMaterialByOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<PmOutsourcingPackingMaterial>().in(PmOutsourcingPackingMaterial::getOrderId, ids));
    }

    public void rollBackMaterials(Long orderId) {
        update(new LambdaUpdateWrapper<>(PmOutsourcingPackingMaterial.class).eq(PmOutsourcingPackingMaterial::getOrderId, orderId)
                .set(PmOutsourcingPackingMaterial::getPackingStatus, WmsPackingStatusEnum.UN_PACKING.getValue())
                .set(PmOutsourcingPackingMaterial::getPackingNum, 0));
    }
}
