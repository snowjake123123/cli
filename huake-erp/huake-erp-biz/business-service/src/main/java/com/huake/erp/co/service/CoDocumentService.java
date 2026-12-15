package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoDocumentMapper;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.co.vo.req.CoDocumentPageSelVo;
import com.huake.erp.co.vo.req.CoDocumentUpsertVo;
import com.huake.erp.co.vo.resp.CoDocumentPageRespVo;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文档表 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS})
public class CoDocumentService extends ServiceImpl<CoDocumentMapper, CoDocument> implements IFileObjService {

    @Resource
    private CoDocumentCategoryService coDocumentCategoryService;
    @Resource
    private CoDocumentCategoryAssociationService coDocumentCategoryAssociationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;


    /**
     * 文档-分页
     *
     * @return 文档分页数据
     */
    public BaseResult<Page<CoDocumentPageRespVo>> page(CoDocumentPageSelVo pageSelVo) {
        pageSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(pageSelVo.getCreateDateEnd())) {
            pageSelVo.setCreateDateEnd(DateUtils.addDays(pageSelVo.getCreateDateEnd(), NumberConstants.ONE));
        }

        // 获取子分类信息
        if (Objects.nonNull(pageSelVo.getCategoryId())) {
            pageSelVo.setCategoryIds(Collections.singletonList(pageSelVo.getCategoryId()));
            if (!Boolean.TRUE.equals(pageSelVo.getCurrentCategory())) {
                pageSelVo.setCategoryIds(
                        coDocumentCategoryService.duplicateSubLevelClassification(pageSelVo.getCategoryId()));
            }
        }
        pageSelVo.setCreateByList(Lists.newArrayList(SecurityUtil.getUser().getUserId()));
        Page<CoDocumentPageRespVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        Page<CoDocumentPageRespVo> result = baseMapper.page(page, pageSelVo);
        // 设置分类
        List<CoDocumentPageRespVo> records = result.getRecords();
        List<Long> relatedIds = records.stream().map(CoDocumentPageRespVo::getRelatedId).toList();
        Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(relatedIds);
        records.forEach(pageRespVo -> {
            if (fileRelatedIdMap.containsKey(pageRespVo.getRelatedId())) {
                SysFileRelated fileRelated = fileRelatedIdMap.get(pageRespVo.getRelatedId());
                pageRespVo.setFilePath(fileRelated.getFilePath());
                pageRespVo.setFileSize(fileRelated.getFileSize());
                pageRespVo.setFileName(fileRelated.getFileName());
                pageRespVo.setFileId(fileRelated.getFileId());
                pageRespVo.setFileExt(fileRelated.getFileExt());
            }
        });
        setCategory(records);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 文档-新增
     *
     * @param upsertVo 请求参数
     * @return 新增是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CoDocumentUpsertVo upsertVo) {
        BaseResult<Object> result = checkInsertData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 新增文档
        CoDocument document = getDocument(upsertVo);
        // 关联文件
        BizFileReq fileReq = upsertVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            sysFileService.updateFileRelated(Lists.newArrayList(fileReq), document.getDocumentId());
            List<BizFileResp> fullFileByObjIdAndObjType = fileRelatedSearchService.getFullFileByObjIdAndObjType(document.getDocumentId(),
                    FileObjTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS.getObjType());
            if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
                document.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
            }
        }
        save(document);
        // 新增文档-分类关联关系
        coDocumentCategoryAssociationService.upsert(document.getDocumentId(), upsertVo.getCategoryIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 我的文档-获取详情
     *
     * @param documentId 我的文档id
     * @return 文档
     */
    public BaseResult<CoDocumentPageRespVo> detail(Long documentId) {
        List<CoDocumentPageRespVo> result = baseMapper.detailInfo(documentId);
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }

        CoDocumentPageRespVo respVo = result.get(0);
        if (!NumberUtil.equals(respVo.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }
        setCategory(result);
        respVo.setFileResp(fileRelatedSearchService.getFullFileByObjId(documentId));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 我的文档-编辑
     *
     * @param upsertVo 参数
     * @return 是否修改成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(CoDocumentUpsertVo upsertVo) {
        // 数据校验
        BaseResult<Object> result = checkEditData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 更新文档
        CoDocument document = getDocument(upsertVo);

        // 更新文档-分类关联关系
        coDocumentCategoryAssociationService.upsert(document.getDocumentId(), upsertVo.getCategoryIds());

        // 关联文件
        BizFileReq fileReq = upsertVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            sysFileService.updateFileRelated(Lists.newArrayList(fileReq), document.getDocumentId());
        }
        List<BizFileResp> fullFileByObjIdAndObjType =
                fileRelatedSearchService.getFullFileByObjIdAndObjType(document.getDocumentId(), FileObjTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS.getObjType());
        if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
            document.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
        }
        updateById(document);
        return BaseResult.ofSuccess();
    }

    /**
     * 我的文档-删除
     *
     * @param documentIds 删除的文档id
     * @return 是否修改成功
     */
    public BaseResult<Object> delete(List<Long> documentIds) {
        if (CollUtil.isEmpty(documentIds)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }
        // 判断文档是否存在
        List<CoDocument> coDocuments = listByIds(documentIds);
        if (CollUtil.isEmpty(coDocuments) || !NumberUtil.equals(documentIds.size(), coDocuments.size())
                || coDocuments.stream()
                .anyMatch(document -> document.getDocumentType() != NumberConstants.ZERO)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }

        // 判断是否存在非本人文档
        if (coDocuments.stream().anyMatch(document ->
                !NumberUtil.equals(document.getCreateBy(), SecurityUtil.getUser().getUserId()))) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_SELF_NOT_DELETE);
        }

        // 删除文档 将文档调整到回收站
        LambdaUpdateWrapper<CoDocument> updateWrapper = new LambdaUpdateWrapper<CoDocument>()
                .set(CoDocument::getDocumentType, NumberConstants.ONE)
                .in(CoDocument::getDocumentId, documentIds);
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 我的文档-删除回收站文档数据
     *
     * @param documentIds 删除的文档id
     * @return 是否删除回收站文档数据
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recycle(List<Long> documentIds) {
        List<CoDocument> coDocuments = listByIds(documentIds);
        if (!NumberUtil.equals(coDocuments.size(), documentIds.size())
                || coDocuments.stream().anyMatch(
                document -> document.getDocumentType() != NumberConstants.ONE)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_RECYCLE_NOT_EXISTS);
        }

        if (coDocuments.stream().anyMatch(document ->
                !NumberUtil.equals(document.getCreateBy(), SecurityUtil.getUser().getUserId()))) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_SELF_NOT_RECYCLE);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 删除文档
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(CoDocument::getCode),
                ColumnUtil.getFieldNameToUnderlineCase(CoDocument::getDocumentId), documentIds, user.getUserId(), baseMapper);

        // 删除关联关系
        coDocumentCategoryAssociationService.deleteByDocumentIds(documentIds);
        // 删除文件信息
        sysFileService.deleteFileByObjIds(documentIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 我的文档-回收站文档恢复
     *
     * @param documentIds 删除的文档id
     * @return 回收站文档恢复
     */
    public BaseResult<Object> recoveryRecycle(List<Long> documentIds) {
        List<CoDocument> coDocuments = listByIds(documentIds);
        if (!NumberUtil.equals(coDocuments.size(), documentIds.size())
                || coDocuments.stream().anyMatch(
                document -> document.getDocumentType() != NumberConstants.ONE)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_RECYCLE_NOT_EXISTS);
        }


        if (coDocuments.stream().anyMatch(document ->
                !NumberUtil.equals(document.getCreateBy(), SecurityUtil.getUser().getUserId()))) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_SELF_NOT_RECOVERY_RECYCLE);
        }

        // 删除文档 将文档调整到回收站
        LambdaUpdateWrapper<CoDocument> updateWrapper = new LambdaUpdateWrapper<CoDocument>()
                .set(CoDocument::getDocumentType, NumberConstants.ZERO)
                .in(CoDocument::getDocumentId, documentIds);
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 新增数据校验
     *
     * @param upsertVo 数据参数
     * @return 是否有误
     */
    private BaseResult<Object> checkInsertData(CoDocumentUpsertVo upsertVo) {
        // 判断分类信息是否存在
        List<Long> categoryIds = upsertVo.getCategoryIds();
        List<CoDocumentCategory> categories = coDocumentCategoryService.listByIds(categoryIds);
        if (!Objects.equals(categories.size(), categoryIds.size())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NOT_EXISTS);
        }
        return null;
    }

    /**
     * 组装document
     *
     * @param upsertVo 参数
     * @return 文档信息
     */
    private CoDocument getDocument(CoDocumentUpsertVo upsertVo) {
        CoDocument document = new CoDocument();
        BeanUtil.copyProperties(upsertVo, document);
        SecurityUserInfo user = SecurityUtil.getUser();
        document.setOrgId(user.getOrgId());
        if (Objects.isNull(upsertVo.getDocumentId())) {
            document.setDocumentId(IdWorker.getId());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.COLLABORATIVE_OFFICE_DOCUMENTS,
                    BizSourceBillTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS,
                    document.getDocumentId(), document.getCode(), user.getOrgId(), user.getTenantId());
            document.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        }
        return document;
    }

    /**
     * 设置分类信息
     *
     * @param records 页面返回数据
     */
    private void setCategory(List<CoDocumentPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> documentIds = records.stream().map(CoDocumentPageRespVo::getDocumentId).toList();
        List<CoDocumentPageRespVo> list = baseMapper.selectCategoryByDocumentIds(documentIds);
        Map<Long, List<CoDocumentCategory>> documentMap = list.stream()
                .collect(Collectors.toMap(CoDocumentPageRespVo::getDocumentId, CoDocumentPageRespVo::getCategories));
        for (CoDocumentPageRespVo r : records) {
            r.setCategories(documentMap.getOrDefault(r.getDocumentId(), Lists.newArrayList()));
        }
    }

    /**
     * 更新数据数据校验
     *
     * @param upsertVo 校验的数据
     * @return 是否有误
     */
    private BaseResult<Object> checkEditData(CoDocumentUpsertVo upsertVo) {
        // 校验文档是否存在
        CoDocument document = getById(upsertVo.getDocumentId());
        if (Objects.isNull(document)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }

        // 是否文档是本人的文档
        if (!NumberUtil.equals(document.getCreateBy(), SecurityUtil.getUser().getUserId())) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_SELF_NOT_MODIFY);
        }
        return checkInsertData(upsertVo);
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
        List<CoDocument> manages = this.list(new LambdaQueryWrapper<CoDocument>()
                .in(CoDocument::getDocumentId, ids));
        for (CoDocument info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCode());
            model.setObjId(info.getDocumentId());
            codes.add(model);
        }
        return codes;
    }
}
