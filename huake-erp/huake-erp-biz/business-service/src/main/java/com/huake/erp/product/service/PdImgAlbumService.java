package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.dao.PdImgAlbumMapper;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.vo.req.PdImgAlbumRelationPdSearchVo;
import com.huake.erp.product.vo.req.PdImgAlbumSearchVo;
import com.huake.erp.product.vo.req.PdImgAlbumUpsertVo;
import com.huake.erp.product.vo.resp.PdImgAlbumRelationPdRespVo;
import com.huake.erp.product.vo.resp.PdImgAlbumVo;
import com.huake.erp.product.vo.resp.PdImgItem;
import com.huake.erp.product.vo.resp.PdImgItemVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品图集表(PdImgAlbum)表服务实现类
 *
 * @author sunxk
 * @since 2023-10-31
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.PRODUCT_PIC})
public class PdImgAlbumService extends ServiceImpl<PdImgAlbumMapper, PdImgAlbum> implements IFileObjService {

    @Resource
    private PdImgAlbumMapper pdImgAlbumMapper;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private SysFileRelatedService fileRelatedService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;


    /**
     * 通过ID查询单条数据
     *
     * @param albumId 主键
     * @return 实例对象
     */
    public BaseResult<PdImgAlbumVo> queryDetailById(Long albumId) {
        PdImgAlbumVo imgAlbumVo = queryById(albumId);
        imgAlbumVo.setFileResps(fileRelatedSearchService.getFullFileByObjId(albumId));
        return BaseResult.ofSuccess(imgAlbumVo);
    }


    public Long selectAlbumCountByCategoryId(Long categoryId) {
        LambdaQueryWrapper<PdImgAlbum> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PdImgAlbum::getCategoryId, categoryId);
        queryWrapper.eq(PdImgAlbum::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectCount(queryWrapper);
    }


    /**
     * 查询产品图集信息
     *
     * @param albumId 图集id
     * @return #{@link PdImgAlbumVo}
     */
    public PdImgAlbumVo queryById(Long albumId) {
        PdImgAlbumVo pdImgAlbum = this.pdImgAlbumMapper.queryById(albumId);
        // 图集属于其它组织时按无数据处理，避免用其它组织的id查看图集
        if (Objects.isNull(pdImgAlbum) || !Objects.equals(pdImgAlbum.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(ProductErrorCode.PD_IMG_ALBUM_NOT_EXIST);
        }
        return pdImgAlbum;
    }


    public BaseResult<Page<PdImgAlbumRelationPdRespVo>> relationPds(PdImgAlbumRelationPdSearchVo searchVo) {
        Page<PdImgAlbumRelationPdRespVo> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        if (Objects.isNull(searchVo.getOrgId())) {
            searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        Page<PdImgAlbumRelationPdRespVo> albumRelationPds = pdImgAlbumMapper.relationPdsByAlbumId(searchVo, page);
        List<PdImgAlbumRelationPdRespVo> records = albumRelationPds.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(albumRelationPds);
        }
        // 获取图库信息
        List<Long> collect = records.stream().map(item -> Optional.ofNullable(item.getSkuPdId()).orElse(item.getPdId())).collect(Collectors.toList());

        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(collect, null);
        Map<Long, List<BizFileResp>> fileMapByObjIds = bizFileResps.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));
        for (PdImgAlbumRelationPdRespVo record : records) {
            Long idToUse = ObjectUtil.isNotNull(record.getSkuPdId()) ? record.getSkuPdId() : record.getPdId();
            List<BizFileResp> files = fileMapByObjIds.get(idToUse);
            if (CollUtil.isNotEmpty(files)) {
                Optional<BizFileResp> bizFileRespOptional = files.stream()
                        .filter(file -> file.getIsMain() == 0)
                        .findFirst();

                bizFileRespOptional.ifPresent(bizFileResp -> {
                    record.setThumbnailFileId(bizFileResp.getFileId());
                    record.setThumbnailFilePath(bizFileResp.getFilePath());
                });
            }
        }
        return BaseResult.ofSuccess(albumRelationPds);
    }


    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<PdImgAlbumVo>> getPage(PdImgAlbumSearchVo searchVo) {
        Page<PdImgAlbum> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        if (Objects.isNull(searchVo.getOrgId())) {
            searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        Page<PdImgAlbumVo> list = pdImgAlbumMapper.getList(page, searchVo);

        // 设置图集主图信息
        handlerMainImage(list.getRecords());
        return BaseResult.ofSuccess(list);
    }

    /**
     * 新增数据
     *
     * @param itemUpsertVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PdImgAlbum> add(PdImgAlbumUpsertVo itemUpsertVo) {
        // 校验图集名称是否存在
        this.checkImgAlbumNameUnique(itemUpsertVo, null);

        // 保存图集
        itemUpsertVo.setAlbumId(IdWorker.getId());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        itemUpsertVo.setOrgId(user.getOrgId());

        // 编码规则设置
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PD_IMG_ALBUM, BizSourceBillTypeEnum.PD_IMG_ALBUM,
                itemUpsertVo.getAlbumId(), itemUpsertVo.getAlbumCode(), user.getOrgId(), user.getTenantId());
        itemUpsertVo.setAlbumCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        this.pdImgAlbumMapper.insert(itemUpsertVo);
        // 保存更新图片
        manageItems(itemUpsertVo);
        return BaseResult.ofSuccess(itemUpsertVo);
    }


    /**
     * 保存更新图片信息
     *
     * @param itemUpsertVo 图片信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void manageItems(PdImgAlbumUpsertVo itemUpsertVo) {
        // 处理文件关联关系
        List<BizFileReq> fileReq = itemUpsertVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, itemUpsertVo.getAlbumId());
    }

    /**
     * 修改数据
     *
     * @param albumUpsertVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(PdImgAlbumUpsertVo albumUpsertVo) {
        // 校验图库名称是否存在
        this.checkImgAlbumNameUnique(albumUpsertVo, albumUpsertVo.getAlbumId());
        // 查询数据库图库
        PdImgAlbum imgAlbum = baseMapper.selectById(albumUpsertVo.getAlbumId());
        BeanUtil.copyProperties(albumUpsertVo, imgAlbum);
        // 保存更新图片
        manageItems(albumUpsertVo);
        return BaseResult.ofSuccess(baseMapper.updateById(imgAlbum));
    }

    /**
     * 校验图库名称是否存在
     *
     * @param pdImgAlbum 图库名称
     * @param albumId    图库id
     */
    private void checkImgAlbumNameUnique(PdImgAlbum pdImgAlbum, Long albumId) {
        // 校验同组织下 是否存在同名部门
        String albumName = pdImgAlbum.getAlbumName();
        LambdaQueryWrapper<PdImgAlbum> qw = new LambdaQueryWrapper<>();
        qw.eq(PdImgAlbum::getAlbumName, albumName);
        qw.eq(PdImgAlbum::getOrgId, pdImgAlbum.getOrgId());
        qw.eq(PdImgAlbum::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(albumId)) {
            qw.ne(PdImgAlbum::getAlbumId, albumId);
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            throw new ServiceException(ProductErrorCode.PD_IMG_ALBUM_EXIST);
        }
    }


    /**
     * 删除产品图库
     *
     * @param ids 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<PdImgAlbum> imgAlbums = listByIds(ids);
        if (CollUtil.isEmpty(imgAlbums)) {
            return BaseResult.ofSuccess();
        }

        // 删除图库信息
        baseMapper.deleteByIds(ids);

        // 删除图库中图片的附件信息
        fileRelatedService.deleteFileRelatedByObjIds(ids);

        // 删除关联档案中的图库信息
        pdImgAlbumRelationService.setAlbumNullByAlbumIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 主图设置
     *
     * @param records 图库列表
     */
    private void handlerMainImage(List<PdImgAlbumVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 获取图库信息
        List<Long> albumIds = records.stream().map(PdImgAlbumVo::getAlbumId).toList();
        List<BizFileResp> fileRespList = fileRelatedSearchService.queryFileRespByObj(albumIds, FileObjTypeEnum.PRODUCT_PIC.getObjType());
        Map<Long, List<BizFileResp>> imgItemMap = fileRespList.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));

        // 主图信息
        for (PdImgAlbumVo r : records) {
            // 无图片
            if (!imgItemMap.containsKey(r.getAlbumId())) {
                continue;
            }
            List<BizFileResp> fileResps = imgItemMap.get(r.getAlbumId());
            List<BizFileResp> list = fileResps.stream().filter(v -> v.getIsMain() != null && v.getIsMain() == 0).toList();
            if (CollUtil.isNotEmpty(list)) {
                BizFileResp fileResp = list.get(0);
                r.setThumbnailFileId(fileResp.getFileId());
                r.setThumbnailFilePath(fileResp.getFilePath());
            }
        }
    }

    /**
     * 查询产品关联图库
     *
     * @param pdId 产品id
     * @return 主图路径
     */
    public List<PdImgItemVo> getPdAlbumImg(Long pdId) {
        PdImgAlbumRelation imgAlbumRelation = pdImgAlbumRelationService.getPdImgAlbumRelationByPdId(pdId);
        List<PdImgItemVo> itemVos = new ArrayList<>();
        if (Objects.nonNull(imgAlbumRelation)) {
            List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(pdId), FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
            Map<Integer, List<BizFileResp>> bizTypeMap = fileResps.stream().filter(v -> Objects.nonNull(v.getBizType())).collect(Collectors.groupingBy(BizFileResp::getBizType));
            bizTypeMap.forEach((k, v) -> {
                if (Objects.equals(k, FileBizTypeEnum.RELEVANT_FILE.getBizType()) || Objects.equals(k, FileBizTypeEnum.PRODUCT_PIC.getBizType())) {
                    imgAlbumRelation.setItemId(v.get(0).getRelatedId());
                    PdImgItemVo itemVo = new PdImgItemVo();
                    itemVo.setImgType(k);
                    List<PdImgItem> imgItems = Lists.newArrayList();
                    v.forEach(b -> {
                        PdImgItem pdImgItem = BeanUtil.copyProperties(b, PdImgItem.class);
                        pdImgItem.setImgPath(b.getFilePath());
                        pdImgItem.setImgName(b.getFileRealName());
                        pdImgItem.setAlbumId(imgAlbumRelation.getAlbumId());
                        pdImgItem.setAlbumCode(imgAlbumRelation.getAlbumCode());
                        pdImgItem.setCategoryName(imgAlbumRelation.getCategoryCnName());
                        Integer isMain = b.getIsMain();
                        pdImgItem.setIsMainImg(isMain != null && isMain == 0);
                        imgItems.add(pdImgItem);
                    });
                    itemVo.setImgItems(imgItems);
                    itemVos.add(itemVo);
                }
            });
        }
        return itemVos;
    }


    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<PdImgAlbum> manages = this.list(new LambdaQueryWrapper<PdImgAlbum>()
                .in(PdImgAlbum::getAlbumId, ids));
        for (PdImgAlbum info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getAlbumCode());
            model.setObjId(info.getAlbumId());
            codes.add(model);
        }
        return codes;
    }
}

