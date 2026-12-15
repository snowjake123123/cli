package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.dao.PdImgAlbumRelationMapper;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.vo.req.PdImgAlbumRelationMainImgReqVo;
import com.huake.erp.product.vo.req.PdImgAlbumRelationRemoveImgVo;
import com.huake.erp.product.vo.req.PdImgAlbumUploadMainImgReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品和图集关联表(PdImgAlbumRelation)表服务实现类
 *
 * @author sunxk
 * @since 2023-11-02
 */
@Service
@Slf4j
public class PdImgAlbumRelationService extends ServiceImpl<PdImgAlbumRelationMapper, PdImgAlbumRelation> {
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PdImgAlbumRelationItemService pdImgAlbumRelationItemService;


    /**
     * 保存产品和图集的关联关系
     *
     * @param pdImgAlbumRelation 筛选条件
     * @return #{@link PdImgAlbumRelation}
     */
    @Transactional(rollbackFor = Exception.class)
    public PdImgAlbumRelation savePdImgRelation(PdImgAlbumRelation pdImgAlbumRelation) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 先解绑 原有图集信息
        handlerHistoryBindData(pdImgAlbumRelation);
        // 再绑定
        pdImgAlbumRelation.setOrgId(orgId);
        super.save(pdImgAlbumRelation);
        // 绑定现有图集信息
        handlerBindData(pdImgAlbumRelation);
        return pdImgAlbumRelation;
    }

    /**
     * 获取产品主图
     *
     * @param pdId 产品id
     * @return #{@link String}
     */
    public String getPdMainImgPathByPdId(Long pdId) {
        PdImgAlbumRelation imgAlbumRelation = selectPdMainImgPathByPdId(pdId);
        if (Objects.nonNull(imgAlbumRelation) && CharSequenceUtil.isNotBlank(imgAlbumRelation.getImgMainPath())) {
            return imgAlbumRelation.getImgMainPath();
        }
        return StringUtil.EMPTY_STRING;
    }


    /**
     * 根据图集id获取产品id
     *
     * @param albumId 图集id
     * @return #{@link List<Long>}
     */
    public List<Long> getPdIdsByAlbumId(Long albumId) {
        return baseMapper.getPdIdsByAlbumId(albumId);
    }


    /**
     * 获取产品主图
     *
     * @param pdId 产品id
     * @return #{@link PdImgAlbumRelation}
     */
    public PdImgAlbumRelation selectPdMainImgPathByPdId(Long pdId) {
        List<PdImgAlbumRelation> pdImgAlbumRelations = selectPdMainImgPathByPdIds(Lists.newArrayList(pdId));
        if (CollUtil.size(pdImgAlbumRelations) > 0) {
            return pdImgAlbumRelations.get(0);
        }
        return null;
    }


    /**
     * 获取产品主图
     *
     * @param pdId 产品id
     * @return #{@link PdImgAlbumRelation}
     */
    public PdImgAlbumRelation getPdImgAlbumRelationByPdId(Long pdId) {
        if (pdId == null) {
            return null;
        }
        List<PdImgAlbumRelation> albumRelations = baseMapper.getPdImgAlbumRelationByPdId(Collections.singletonList(pdId));
        return CollUtil.isNotEmpty(albumRelations) ? albumRelations.get(0) : null;
    }

    /**
     * 获取产品主图
     *
     * @param pdIds 产品id
     * @return #{@link PdImgAlbumRelation}
     */
    public List<PdImgAlbumRelation> getPdImgAlbumRelationByPdId(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getPdImgAlbumRelationByPdId(pdIds);
    }


    /**
     * 批量获取产品主图
     *
     * @param pdIds 产品ids
     * @return #{@link List<PdImgAlbumRelation>}
     */
    public List<PdImgAlbumRelation> selectPdMainImgPathByPdIds(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        // 默认显示主图 如果没有主图 显示第一张图
        return baseMapper.selectPdMainImgPathByPdIds(pdIds);
    }

    /**
     * 获取产品图片 首先获取主图 其次获取第一张图片
     *
     * @param pdIds 产品id
     * @return 产品图片信息
     */
    public List<PdImgAlbumRelation> selectImgPath(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        // 默认显示主图 如果没有主图 显示第一张图
        return baseMapper.selectPdMainImgPathByPdIds(pdIds);
    }


    /**
     * 批量设置产品主图
     *
     * @param records       产品关联类
     * @param pdIdField     产品id字段
     * @param filePathField 主图路径字段
     * @param <T>           record
     */
    public <T> void setPdMainImgPathByPdIds(List<T> records, Function<T, Long> pdIdField, String filePathField) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> pdIds = records.stream().map(pdIdField).toList();
        Map<Long, String> mainImgPathMap = selectPdMainImgPathMap(pdIds);
        for (T t : records) {
            BeanUtil.setProperty(t, filePathField, mainImgPathMap.getOrDefault(pdIdField.apply(t), StringUtils.EMPTY));
        }
    }


    /**
     * 批量获取产品主图
     *
     * @param pdIds 产品ids
     * @return #{@link Map<Long, String>}
     */
    public Map<Long, String> selectPdMainImgPathMap(List<Long> pdIds) {
        List<PdImgAlbumRelation> pdImgAlbumRelations = this.selectPdMainImgPathByPdIds(pdIds);
        return pdImgAlbumRelations.stream().collect(
                Collectors.toMap(PdImgAlbumRelation::getPdId, PdImgAlbumRelation::getImgMainPath, (existingValue, newValue) -> newValue));
    }

    /**
     * 设置图集为空
     *
     * @param albumIds 图集ids
     */
    public void setAlbumNullByAlbumIds(List<Long> albumIds) {
        LambdaUpdateWrapper<PdImgAlbumRelation> updateWrapper = new LambdaUpdateWrapper<PdImgAlbumRelation>()
                .set(PdImgAlbumRelation::getAlbumId, NumberConstants.ZERO)
                .in(PdImgAlbumRelation::getAlbumId, albumIds);
        update(updateWrapper);
    }


    /**
     * 历史数据处理
     * 删除历史档案图片
     * 删除附件对应的关系
     *
     * @param pdImgAlbumRelation 历史数据处理
     */
    private void handlerHistoryBindData(PdImgAlbumRelation pdImgAlbumRelation) {
        if (ObjectUtil.isNull(pdImgAlbumRelation.getSkuPdId())) {
            List<PdImgAlbumRelation> imgAlbumRelations =
                    baseMapper.getByPdIds(Collections.singletonList(pdImgAlbumRelation.getPdId()));
            if (CollUtil.isEmpty(imgAlbumRelations)) {
                return;
            }
            List<Long> relationIds = imgAlbumRelations.stream().map(PdImgAlbumRelation::getRelationId).toList();
            removeByIds(relationIds);
            // 删除档案图片以及图集附件信息
            sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(Collections.singletonList(pdImgAlbumRelation.getPdId()), FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        } else {
            List<PdImgAlbumRelation> pdImgAlbumRelations = baseMapper.selectList(new LambdaQueryWrapper<PdImgAlbumRelation>()
                    .eq(PdImgAlbumRelation::getPdId, pdImgAlbumRelation.getPdId())
                    .eq(PdImgAlbumRelation::getSkuPdId, pdImgAlbumRelation.getSkuPdId()));
            if (CollUtil.isEmpty(pdImgAlbumRelations)) {
                return;
            }
            List<Long> relationIds = pdImgAlbumRelations.stream().map(PdImgAlbumRelation::getRelationId).toList();
            removeByIds(relationIds);
            // 删除档案图片以及图集附件信息
            sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(Collections.singletonList(pdImgAlbumRelation.getSkuPdId()), FileObjTypeEnum.PRODUCT_SKU_IMAGE.getObjType());
        }
    }


    /**
     * 设置主图
     *
     * @param mainImgReqVo 主图信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> setPdMainImg(PdImgAlbumRelationMainImgReqVo mainImgReqVo) {
        // 设置当前产品主图为非主图
        LambdaUpdateWrapper<SysFileRelated> updateWrapper = new LambdaUpdateWrapper<>();
        if (ObjectUtil.isNull(mainImgReqVo.getSkuPdId())) {
            updateWrapper.eq(SysFileRelated::getObjId, mainImgReqVo.getPdId())
                    .eq(SysFileRelated::getObjType, FileObjTypeEnum.PRODUCT_IMAGE.getObjType())
                    .set(SysFileRelated::getIsMain, FileMainImgEnum.NOT_FILE_MAIN.getValue());
        } else {
            updateWrapper.eq(SysFileRelated::getObjId, mainImgReqVo.getSkuPdId())
                    .eq(SysFileRelated::getObjType, FileObjTypeEnum.PRODUCT_SKU_IMAGE.getObjType())
                    .set(SysFileRelated::getIsMain, FileMainImgEnum.NOT_FILE_MAIN.getValue());
        }
        sysFileRelatedService.update(updateWrapper);
        //删除手动上传的图片
//        sysFileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
//                .eq(SysFileRelated::getObjId, mainImgReqVo.getPdId())
//                .eq(SysFileRelated::getObjType, FileObjTypeEnum.PRODUCT_IMAGE.getObjType())
//                .eq(SysFileRelated::getBizType, FileBizTypeEnum.PRODUCT_PIC_ONESELF.getBizType())
//                .set(SysFileRelated::getDeleteFlag, NormalDeleteEnum.DELETED.getKey()));
        // 更新当前文件关联表主键id为主图（此处因为枚举定义问题，true代表取消主图， false表示设为主图，很奇怪）
        if (Boolean.FALSE.equals(mainImgReqVo.getIsMain())) {
            sysFileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
                    .eq(SysFileRelated::getRelatedId, mainImgReqVo.getId())
                    .set(SysFileRelated::getIsMain, FileMainImgEnum.IS_FILE_MAIN.getValue()));
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 删除产品主图
     *
     * @param pdIds 产品id
     */
    @Transactional(rollbackFor = Exception.class)
    public void deletePdMainImg(List<Long> pdIds) {
        // 获取产品图片信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        if (CollUtil.isEmpty(fileRespList)) {
            return;
        }
        // 将自己上传的主图信息删除
        List<Long> removeRelatedId = fileRespList.stream().filter(f -> Objects.equals(FileBizTypeEnum.PRODUCT_PIC_ONESELF.getBizType(), f.getBizType()))
                .map(BizFileResp::getRelatedId).toList();
        sysFileRelatedService.deleteRelatedByIds(removeRelatedId);

        // 将自己上传的主图信息删除
        List<Long> updateRelatedId = fileRespList.stream().filter(f -> !removeRelatedId.contains(f.getRelatedId()))
                .filter(f -> Objects.equals(FileMainImgEnum.IS_FILE_MAIN.getValue(), f.getIsMain()))
                .map(BizFileResp::getRelatedId).toList();
        if (CollUtil.isNotEmpty(updateRelatedId)) {
            sysFileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
                    .in(SysFileRelated::getRelatedId, updateRelatedId)
                    .set(SysFileRelated::getIsMain, FileMainImgEnum.NOT_FILE_MAIN.getValue()));
        }
    }


    /**
     * 上传图片并设置主图
     *
     * @param pdId   产品id
     * @param fileId 文件id
     */
    public void uploadAndSetMainImg(Long pdId, Long fileId, List<BizFileReq> fileReq) {
        if (ObjectUtil.hasNull(pdId, fileId)) {
            return;
        }
        PdImgAlbumUploadMainImgReqVo mainImgReqVo = new PdImgAlbumUploadMainImgReqVo();
        mainImgReqVo.setPdId(pdId);
        mainImgReqVo.setFileId(fileId);
        mainImgReqVo.setFileReq(fileReq);
        uploadAndSetMainImg(mainImgReqVo);
    }

    /**
     * 上传图片并设置主图
     *
     * @param mainImgReqVo 主图信息
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> uploadAndSetMainImg(PdImgAlbumUploadMainImgReqVo mainImgReqVo) {
        // 删除手动上传的文件
        pdImgAlbumRelationItemService.deleteUploadMainImg(mainImgReqVo.getPdId());

        // 判断产品是否关联图集信息
        PdImgAlbumRelation imgAlbumRelation = createOrGetRelation(mainImgReqVo.getPdId());

        // 新增图片文件关联关系
        sysFileService.updateFileRelated(mainImgReqVo.getFileReq(), imgAlbumRelation.getPdId());
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjId(imgAlbumRelation.getPdId());
        List<BizFileResp> mainResps = fileResps.stream().filter(f -> Objects.equals(f.getFileId(), mainImgReqVo.getFileId())).toList();
        if (CollUtil.isEmpty(mainResps)) {
            // 产品关联图片信息
            Long itemId = pdImgAlbumRelationItemService.saveImgItem(imgAlbumRelation.getRelationId(), fileResps.get(0).getRelatedId());
            // 新增|更新主图信息
            imgAlbumRelation.setItemId(itemId);
        } else {
            imgAlbumRelation.setItemId(null);
        }
        saveOrUpdate(imgAlbumRelation);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除图片
     *
     * @param reqVo 删除图片信息
     * @return BaseResult
     */
    public BaseResult<Object> deleteByRelationIds(PdImgAlbumRelationRemoveImgVo reqVo) {
        // 获取产品档案关联关系
        if (ObjectUtil.isNull(reqVo.getSkuPdId())) {
            PdImgAlbumRelation relation = getPdImgAlbumRelationByPdId(reqVo.getPdId());
            if (Objects.isNull(relation)) {
                return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
            }
            // 删除图片附件信息
            sysFileRelatedService.deleteRelatedByIds(Collections.singletonList(reqVo.getFileId()), reqVo.getPdId(), FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        } else {
            List<PdImgAlbumRelation> pdSkuImgAlbumRelationByPdId = getPdSkuImgAlbumRelationByPdId(reqVo.getPdId());
            if (CollUtil.isEmpty(pdSkuImgAlbumRelationByPdId)) {
                return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
            }
            long count = pdSkuImgAlbumRelationByPdId.stream().filter(item -> item.getSkuPdId().equals(reqVo.getSkuPdId())).count();
            if (count == 0) {
                return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
            }
            // 删除图片附件信息
            sysFileRelatedService.deleteRelatedByIds(Collections.singletonList(reqVo.getFileId()), reqVo.getSkuPdId(), FileObjTypeEnum.PRODUCT_SKU_IMAGE.getObjType());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 新数据绑定处理
     *
     * @param pdImgAlbumRelation 新数据
     */
    private void handlerBindData(PdImgAlbumRelation pdImgAlbumRelation) {
        //根据图集id获取图集下的sys_related数据信息
        List<SysFileRelated> oldRelatedData = fileRelatedSearchService.getFileRelatedByObjId(pdImgAlbumRelation.getAlbumId());
        //更新关联业务id到产品id
        List<SysFileRelated> addedRelatedData = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        Integer objType;
        Long objId;
        for (SysFileRelated related : oldRelatedData) {
            related.setRelatedId(IdWorker.getId());
            if (ObjectUtil.isNull(pdImgAlbumRelation.getSkuPdId())) {
                objId = pdImgAlbumRelation.getPdId();
                objType = FileObjTypeEnum.PRODUCT_IMAGE.getObjType();
            } else {
                objId = pdImgAlbumRelation.getSkuPdId();
                objType = FileObjTypeEnum.PRODUCT_SKU_IMAGE.getObjType();
            }
            related.setObjId(objId);
            related.setObjType(objType);
            related.setCreateTime(new Date());
            related.setOrgId(user.getOrgId());
            related.setCreateBy(user.getUserId());
            addedRelatedData.add(related);
        }
        //保存关联文件数据
        sysFileRelatedService.saveFileRelated(addedRelatedData);
    }


    /**
     * 生成或者获取产品关联关系
     *
     * @param pdId 产品id
     * @return 产品关联关系
     */
    private PdImgAlbumRelation createOrGetRelation(Long pdId) {
        PdImgAlbumRelation imgAlbumRelation = getPdImgAlbumRelationByPdId(pdId);
        return Objects.isNull(imgAlbumRelation) ? newRelation(pdId) : imgAlbumRelation;
    }

    /**
     * 给还没有图集关联的产品各建一条不挂图集的关联。产品主图按「图集关联 + 主图文件」查询，没有关联时主图不显示。
     *
     * @param pdIds 产品id
     */
    public void ensureRelations(Collection<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        Set<Long> related = getPdImgAlbumRelationByPdId(new ArrayList<>(pdIds)).stream()
                .map(PdImgAlbumRelation::getPdId).collect(Collectors.toSet());
        List<PdImgAlbumRelation> created = pdIds.stream().filter(pdId -> !related.contains(pdId)).map(this::newRelation).toList();
        if (CollUtil.isNotEmpty(created)) {
            saveBatch(created);
        }
    }

    private PdImgAlbumRelation newRelation(Long pdId) {
        PdImgAlbumRelation relation = new PdImgAlbumRelation();
        relation.setPdId(pdId);
        relation.setAlbumId(NumberConstants.LONG_ZERO);
        relation.setRelationId(IdWorker.getId(relation));
        return relation;
    }

    public long countByPdId(Long pdId) {
        return baseMapper.countByPdId(pdId);
    }

    public List<PdImgAlbumRelation> getPdSkuImgAlbumRelationByPdId(Long pdId) {
        return baseMapper.getPdSkuImgAlbumRelationByPdId(pdId);
    }

    public Object removeSkuImages(List<Long> skuPdIds) {
        // 删除skuPdId与图集的关联关系
        baseMapper.deletePdSkuImgRelations(skuPdIds);

        //删除图片附件信息
        sysFileService.deleteFileByObjIds(skuPdIds);
        return null;
    }
}
