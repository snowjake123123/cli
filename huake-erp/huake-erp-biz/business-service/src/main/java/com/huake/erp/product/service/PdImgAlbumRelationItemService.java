package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.dao.PdImgAlbumRelationItemMapper;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.entity.PdImgAlbumRelationItem;
import com.huake.erp.product.enums.PdImgTypeEnum;
import com.huake.erp.product.vo.resp.PdImgAlbumRelationVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 产品图片信息表 服务类
 *
 * @author heyangyang
 * @since 2024-03-29
 */
@Service
public class PdImgAlbumRelationItemService extends ServiceImpl<PdImgAlbumRelationItemMapper, PdImgAlbumRelationItem> {
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private SysFileRelatedService fileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 根据产品id获取产品图片信息
     *
     * @param pdId 产品id
     * @return 产品图片信息
     */
    public PdImgAlbumRelationVo getEncapsulationPdAlbumImg(Long pdId) {
        PdImgAlbumRelationVo relationVo = new PdImgAlbumRelationVo();
        PdImgAlbumRelation imgAlbumRelation = pdImgAlbumRelationService.getPdImgAlbumRelationByPdId(pdId);
        if (Objects.isNull(imgAlbumRelation)) {
            relationVo.setAlbumId(NumberConstants.LONG_ZERO);
            relationVo.setImgItemList(Collections.emptyList());
            return relationVo;
        }
        relationVo.setFileResps(fileRelatedSearchService.getFullFileByObjId(pdId));
        relationVo.setAlbumId(imgAlbumRelation.getAlbumId());
        return relationVo;
    }

    public List<PdImgAlbumRelationVo> getPdAlbumSkuImg(Long pdId) {
        //通过pdId查询自己存在图库的skuId
        List<PdImgAlbumRelation> pdSkuImgAlbumRelations = pdImgAlbumRelationService.getPdSkuImgAlbumRelationByPdId(pdId);
        if (CollUtil.isEmpty(pdSkuImgAlbumRelations)) {
            return Collections.emptyList();
        }
        List<Long> skePdIds = pdSkuImgAlbumRelations.stream().map(PdImgAlbumRelation::getSkuPdId).toList();


        //根据pdId查询对应的文件信息
        Map<Long, List<BizFileResp>> fullFileMapByObjId = fileRelatedSearchService.getFullFileMapByObjId(skePdIds, FileObjTypeEnum.PRODUCT_SKU_IMAGE.getObjType());

        List<PdImgAlbumRelationVo> list = new ArrayList<>();
        for (PdImgAlbumRelation pdImgAlbumRelation : pdSkuImgAlbumRelations) {
            PdImgAlbumRelationVo resultVo = new PdImgAlbumRelationVo();
            resultVo.setAlbumId(pdImgAlbumRelation.getAlbumId());
            resultVo.setPdId(pdImgAlbumRelation.getPdId());
            resultVo.setSkuPdId(pdImgAlbumRelation.getSkuPdId());
            resultVo.setSkuPdCode(pdImgAlbumRelation.getSkuPdCode());
            resultVo.setCreateName(pdImgAlbumRelation.getCreateName());
            resultVo.setCreateTime(pdImgAlbumRelation.getCreateTime());
            resultVo.setFileResps(fullFileMapByObjId.get(pdImgAlbumRelation.getSkuPdId()));
            list.add(resultVo);
        }
        return list;
    }

    /**
     * 删除上传的图片
     *
     * @param pdId 产品id
     */
    public void deleteUploadMainImg(Long pdId) {
        // 没有关联的产品信息
        PdImgAlbumRelation imgAlbumRelation = pdImgAlbumRelationService.getPdImgAlbumRelationByPdId(pdId);
        if (Objects.isNull(imgAlbumRelation)) {
            return;
        }

        // 获取自动上传的主图信息
        List<PdImgAlbumRelationItem> pdImgItemVo = baseMapper
                .getImgItemsByRelationIds(Collections.singletonList(imgAlbumRelation.getRelationId()));
        List<PdImgAlbumRelationItem> relationItems = pdImgItemVo.stream()
                .filter(item -> Objects.equals(item.getImgType(), PdImgTypeEnum.AUTOMATICALLY_UPLOAD_MAIN_IMAGE.getImgType()))
                .toList();

        if (CollUtil.isEmpty(relationItems)) {
            return;
        }

        // 删除自动上传的主图信息
        List<Long> removeItemIds = relationItems.stream().map(PdImgAlbumRelationItem::getItemId).toList();
        removeByIds(removeItemIds);

        // 删除关联文件
        List<Long> fileRelatedIds = relationItems.stream().map(PdImgAlbumRelationItem::getFileId).toList();
        fileRelatedService.deleteRelatedByRelateIds(fileRelatedIds);
    }

    /**
     * 保存图片信息
     *
     * @param relationId    关联图集id
     * @param fileRelatedId 文件id
     * @return 图片信息id
     */
    public Long saveImgItem(Long relationId, Long fileRelatedId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PdImgAlbumRelationItem pdImgAlbumRelationItem = new PdImgAlbumRelationItem();
        pdImgAlbumRelationItem.setRelationId(relationId);
        pdImgAlbumRelationItem.setRelatedId(fileRelatedId);
        pdImgAlbumRelationItem.setImgType(PdImgTypeEnum.AUTOMATICALLY_UPLOAD_MAIN_IMAGE.getImgType());
        pdImgAlbumRelationItem.setCreateBy(user.getUserId());
        pdImgAlbumRelationItem.setCreateTime(new Date());
        pdImgAlbumRelationItem.setUpdateBy(user.getUserId());
        pdImgAlbumRelationItem.setUpdateTime(new Date());
        pdImgAlbumRelationItem.setOrgId(user.getOrgId());
        pdImgAlbumRelationItem.setTenantId(user.getTenantId());

        // 新增产品信息
        save(pdImgAlbumRelationItem);
        return pdImgAlbumRelationItem.getItemId();
    }
}
