package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoPublicDocumentMapper;
import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.co.entity.CoPublicDocCategoryRelated;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.vo.req.CoDocBatchEditReqVo;
import com.huake.erp.co.vo.req.CoPublicDocumentReqVo;
import com.huake.erp.co.vo.resp.CoPublicDocDetailVo;
import com.huake.erp.co.vo.resp.CoPublicDocumentPageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.DocCategoryAuthUpsertVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公共文档表(CoPublicDocument)表服务实现类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.PUBLIC_DOCUMENTS})
public class CoPublicDocumentService extends ServiceImpl<CoPublicDocumentMapper, CoPublicDocument> implements IFileObjService {
    @Resource
    private CoPublicDocCategoryService categoryService;
    @Resource
    private DocCategoryAuthorizeService authorizeService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private CoPublicDocCategoryRelatedService categoryRelatedService;
    @Resource
    private SysCodeRuleBillService codeRuleService;

    /**
     * 文档-分页
     *
     * @return 文档分页数据
     */
    public BaseResult<Page<CoPublicDocumentPageVo>> page(CoPublicDocumentReqVo pageSelVo) {
        log.info("query public document page:{}", pageSelVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        pageSelVo.setOrgId(user.getOrgId());
        if (Objects.nonNull(pageSelVo.getCreateDateEnd())) {
            pageSelVo.setCreateDateEnd(DateUtils.addDays(pageSelVo.getCreateDateEnd(), NumberConstants.ONE));
        }
        // 获取分类信息
        Long categoryId = pageSelVo.getCategoryId();
        //判断是否拥有当前分类权限
        if (Objects.nonNull(categoryId) && !NumberUtil.equals(categoryId, NumberConstants.LONG_ZERO)
                && Boolean.TRUE.equals(!authorizeService.checkCateGoryAuth(CollUtil.toList(categoryId), DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.NO_AUTH_PARENT_CATEGORY);
        }
        Page<CoPublicDocumentPageVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        if (Objects.isNull(categoryId)) {
            pageSelVo.setCategoryIds(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY));
            /*if (!Boolean.TRUE.equals(pageSelVo.getCurrentCategory())) {
                pageSelVo.setCategoryIds(
                        categoryService.selectSubordinateCategoryIds(categoryId));
            }*/
        } else {
            pageSelVo.setCategoryIds(CollUtil.toList(categoryId));
        }
        List<CoPublicDocCategoryRelated> allDoc = categoryRelatedService.list(new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                .in(CollUtil.isNotEmpty(pageSelVo.getCategoryIds()),
                        CoPublicDocCategoryRelated::getCategoryId, pageSelVo.getCategoryIds()));
        if (CollUtil.isEmpty(allDoc)) {
            return BaseResult.ofSuccess(page);
        }
        // TODO: 2023/12/23 查空需要调整
        List<Long> userAuthIds = baseMapper.selectAuthDocIds(user.getOrgId(), user.getUserId(), pageSelVo.getCategoryIds());
        log.info("userAuthIds:{}", userAuthIds);
        if ((CollUtil.isEmpty(userAuthIds) && !user.isOrgGeneralManager())) {
            return BaseResult.ofSuccess(page);
        }
        pageSelVo.setDocIds(userAuthIds);
        if (user.isOrgGeneralManager()) {
            pageSelVo.setDocIds(allDoc.stream().map(CoPublicDocCategoryRelated::getDocumentId).toList());
        }
        page = baseMapper.page(page, pageSelVo);
        List<CoPublicDocumentPageVo> records = page.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(page);
        }
        List<Long> relatedIds = records.stream().map(CoPublicDocumentPageVo::getRelatedId).toList();
        Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(relatedIds);
        records.forEach(documentPageVo -> {
            if (fileRelatedIdMap.containsKey(documentPageVo.getRelatedId())) {
                SysFileRelated fileRelated = fileRelatedIdMap.get(documentPageVo.getRelatedId());
                documentPageVo.setFilePath(fileRelated.getFilePath());
                documentPageVo.setFileSize(fileRelated.getFileSize());
                documentPageVo.setFileName(fileRelated.getFileName());
                documentPageVo.setFileId(fileRelated.getFileId());
                documentPageVo.setFileExt(fileRelated.getFileExt());
            }
        });
        Map<Long, DocCategoryAuthRespVo> authRespVoMap =
                authorizeService.selectCategoryAuth(records.stream().map(CoPublicDocumentPageVo::getDocumentId).toList(),
                        DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        String all = i18nConverter.convertConstant(CommonConstants.ALL, UserLocaleContextHolder.getLocale());
        records.forEach(r -> {
            DocCategoryAuthRespVo docCategoryAuthRespVo = authRespVoMap.get(r.getDocumentId());
            if (Objects.isNull(docCategoryAuthRespVo)) {
                r.setAuthDeptName(all);
                r.setAuthUserName(all);
                return;
            }
            r.setAuthUserName(docCategoryAuthRespVo.getAuthUserName());
            r.setAuthDeptName(docCategoryAuthRespVo.getAuthDeptName());
            if (CollUtil.isNotEmpty(docCategoryAuthRespVo.getUsers())) {
                r.setUserIds(docCategoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            }
            if (CollUtil.isNotEmpty(docCategoryAuthRespVo.getDepts())) {
                r.setDeptIds(docCategoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            }
        });
        return BaseResult.ofSuccess(page);
    }

    /**
     * 文档-新增
     *
     * @return 新增是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CoPublicDocument document) {
        log.info("insert public document:{}", document);
        BaseResult<Object> result = checkInsertData(document);
        if (Boolean.FALSE.equals(result.isSuccess())) {
            return result;
        }
        document.setDocumentId(IdWorker.getId());
        document.setDocumentType(NumberConstants.ZERO);
        document.setOrgId(SecurityUtil.getUser().getOrgId());
        SecurityUserInfo user = SecurityUtil.getUser();
        document.setCode(codeRuleService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.PUBLIC_DOCUMENTS,
                        BizSourceBillTypeEnum.PUBLIC_DOCUMENT, document.getDocumentId(),
                        document.getCode(), user.getOrgId(), user.getTenantId())));
        // 关联文件
        List<BizFileReq> fileReq = document.getFileReq();
        if (CollUtil.isNotEmpty(fileReq)) {
            sysFileService.updateFileRelated(fileReq, document.getDocumentId());
            List<BizFileResp> fullFileByObjIdAndObjType = fileRelatedSearchService.getFullFileByObjIdAndObjType(document.getDocumentId(),
                    FileObjTypeEnum.PUBLIC_DOCUMENTS.getObjType());
            if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
                document.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
            }
        }
        save(document);
        // 新增文档-分类关联关系
        if (CollUtil.isNotEmpty(document.getCategoryIds())) {
            categoryRelatedService.upsert(document.getDocumentId(), document.getCategoryIds());
        }
        authhandle(document);
        return BaseResult.ofSuccess();
    }

    /**
     * 我的文档-获取详情
     *
     * @param documentId 我的文档id
     * @return 文档
     */
    public BaseResult<CoPublicDocDetailVo> detail(Long documentId) {
        log.info("detail public documentId:{}", documentId);
        CoPublicDocDetailVo result = new CoPublicDocDetailVo();
        CoPublicDocument doc = baseMapper.detailInfo(documentId);
        if (Objects.isNull(doc) || !NumberUtil.equals(doc.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.DOCUMENT_NOT_EXISTS);
        }
        //获取文件信息
        doc.setFileResp(fileRelatedSearchService.getFullFileByObjId(documentId));
        doc.setCategoryIds(categoryRelatedService.getCategoryIdByDocId(CollUtil.toList(documentId)).stream().toList());
        DocCategoryAuthRespVo docCategoryAuthRespVo = authorizeService.selectCategoryAuth(documentId,
                DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        if (Objects.nonNull(docCategoryAuthRespVo)) {
            doc.setUserIds(docCategoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            doc.setDeptIds(docCategoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            result.setAuthResp(docCategoryAuthRespVo);
        }
        result.setDocument(doc);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 我的文档-编辑
     *
     * @return 是否修改成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(CoPublicDocument document) {
        log.info("edit public document:{}", document);
        // 数据校验
        if (CollUtil.isEmpty(document.getCategoryIds())) {
            throw new ServiceException(CoErrorCode.E71706);
        }
        // 校验文档是否存在
        CoPublicDocument doc = getById(document.getDocumentId());
        if (Objects.isNull(doc)) {
            return BaseResult.ofFail(CoErrorCode.DOCUMENT_NOT_EXISTS);
        }
        List<CoPublicDocCategoryRelated> coPublicDocCategoryRelateds = categoryRelatedService.list(new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                .eq(CoPublicDocCategoryRelated::getDocumentId, document.getDocumentId()));
        //判断当前分类权限中是否拥有至少一个分类的权限
        if (Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(document.getCategoryIds(), DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.CURRENT_EXISTS_NO_AUTH_CATEGORY);
        }
        if (!CollUtil.containsAny(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY),
                coPublicDocCategoryRelateds.stream().map(CoPublicDocCategoryRelated::getCategoryId).toList())) {
            return BaseResult.ofFail(CoErrorCode.SOURCE_EXISTS_NO_AUTH_CATEGORY);
        }
        if (!checkDocAuth(document.getDocumentId())) {
            return BaseResult.ofFail(CoErrorCode.DOCUMENT_NO_AUTH);
        }
        BaseResult<Object> result = checkInsertData(document);
        if (Boolean.FALSE.equals(result.isSuccess())) {
            return result;
        }
        List<BizFileResp> fullFileByObjIdAndObjType = fileRelatedSearchService.getFullFileByObjIdAndObjType(document.getDocumentId(),
                FileObjTypeEnum.PUBLIC_DOCUMENTS.getObjType());
        if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
            document.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
        }
        updateById(document);
        // 新增文档-分类关联关系
        if (CollUtil.isNotEmpty(document.getCategoryIds())) {
            categoryRelatedService.upsert(document.getDocumentId(), document.getCategoryIds());
        }
        authhandle(document);
        return BaseResult.ofSuccess();
    }

    private boolean checkDocAuth(Long documentId) {
        log.info("checkDocAuth documentId:{}", documentId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return true;
        }
        DocCategoryAuthRespVo docCategoryAuthRespVo = authorizeService.selectCategoryAuth(documentId, DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        if (Objects.isNull(docCategoryAuthRespVo)
                || (CollUtil.isEmpty(docCategoryAuthRespVo.getUsers())
                && CollUtil.isEmpty(docCategoryAuthRespVo.getDepts()))) {
            Set<Long> categoryIds = categoryRelatedService.getCategoryIdByDocId(CollUtil.toList(documentId));
            docCategoryAuthRespVo = categoryService.selectSpecificCategoryAuth(CollUtil.newArrayList(categoryIds)).getData();
        }
        List<Long> deptIds = docCategoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
        List<Long> userIds = docCategoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList();
        List<CurrUserDeptRespVo> deptList = user.getDeptList();
        return CollUtil.contains(userIds, user.getUserId()) || CollUtil.containsAny(deptIds, deptList.stream().map(CurrUserDeptRespVo::getDeptId).toList());
    }

    /**
     * 判断文档是否授权
     *
     * @return true：已授权
     */
    public Boolean checkDocsAuth(List<Long> docIds) {
        log.info("checkDocsAuth docIds:{}", docIds);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return true;
        }
        List<Long> userDeptIds = user.getDeptList().stream().map(CurrUserDeptRespVo::getDeptId).toList();
        Map<Long, DocCategoryAuthRespVo> docAuthMap = authorizeService.selectCategoryAuth(docIds, DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        boolean flag = Boolean.TRUE;
        for (Long id : docAuthMap.keySet()) {
            DocCategoryAuthRespVo docAuth = docAuthMap.get(id);
            if (Objects.nonNull(docAuth)) {
                List<SysDeptListVo> depts = docAuth.getDepts();
                List<SysUserListVo> users = docAuth.getUsers();
                if (CollUtil.isNotEmpty(depts)) {
                    List<Long> deptIds = depts.stream().map(SysDeptListVo::getDeptId).toList();
                    if (!CollUtil.containsAny(deptIds, userDeptIds)) {
                        flag = Boolean.FALSE;
                    }
                }
                if (CollUtil.isNotEmpty(users)) {
                    List<Long> userIds = users.stream().map(SysUserListVo::getUserId).toList();
                    if (!CollUtil.contains(userIds, user.getUserId())) {
                        flag = Boolean.FALSE;
                    }
                }
            }
        }
        return flag;
    }

    private void authhandle(CoPublicDocument document) {
        DocCategoryAuthUpsertVo authUpsertVo = new DocCategoryAuthUpsertVo();
        authUpsertVo.setObjType(DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        authUpsertVo.setObjIds(CollUtil.newArrayList(document.getDocumentId()));
        authUpsertVo.setDeptIds(document.getDeptIds());
        authUpsertVo.setUserIds(document.getUserIds());
        authorizeService.categoryAuth(authUpsertVo);
    }

    /**
     * 公共文档-删除
     *
     * @param documentIds 删除的文档id
     * @return 是否修改成功
     */
    public BaseResult<Object> delete(List<Long> documentIds) {
        log.info("delete documentIds:{}", documentIds);
        if (CollUtil.isEmpty(documentIds)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }
        // 判断文档是否存在
        List<CoPublicDocument> coDocuments = listByIds(documentIds);
        if (CollUtil.isEmpty(coDocuments) || !NumberUtil.equals(documentIds.size(), coDocuments.size())
                || coDocuments.stream()
                .anyMatch(document -> document.getDocumentType() != NumberConstants.ZERO)) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NOT_EXISTS);
        }
        //判断是否拥有当前分类权限
        Set<Long> categoryIds = categoryRelatedService.getCategoryIdByDocId(documentIds);
        if (!SecurityUtil.getUser().isOrgGeneralManager()
                && !CollUtil.containsAny(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY),
                categoryIds)) {
            return BaseResult.ofFail(CoErrorCode.SOURCE_EXISTS_NO_AUTH_CATEGORY);
        }
        if (!SecurityUtil.getUser().isOrgGeneralManager() && !checkDocsAuth(documentIds)) {
            return BaseResult.ofFail(CoErrorCode.EXISTS_DOCUMENT_NO_AUTH);
        }
        // 删除文档 将文档调整到回收站
        LambdaUpdateWrapper<CoPublicDocument> updateWrapper = new LambdaUpdateWrapper<CoPublicDocument>()
                .set(CoPublicDocument::getDocumentType, NumberConstants.ONE)
                .in(CoPublicDocument::getDocumentId, documentIds);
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
        log.info("recycle documentIds:{}", documentIds);
        List<CoPublicDocument> coDocuments = listByIds(documentIds);
        //判断是否拥有当前分类权限
        //判断是否拥有当前分类权限
        Set<Long> categoryIds = categoryRelatedService.getCategoryIdByDocId(documentIds);
        if (!SecurityUtil.getUser().isOrgGeneralManager()
                && !CollUtil.containsAny(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY),
                categoryIds)) {
            return BaseResult.ofFail(CoErrorCode.SOURCE_EXISTS_NO_AUTH_CATEGORY);
        }
        if (!SecurityUtil.getUser().isOrgGeneralManager() && Boolean.TRUE.equals(!checkDocsAuth(documentIds))) {
            return BaseResult.ofFail(CoErrorCode.EXISTS_DOCUMENT_NO_AUTH);
        }
        if (!NumberUtil.equals(coDocuments.size(), documentIds.size())
                || coDocuments.stream().anyMatch(
                document -> document.getDocumentType() != NumberConstants.ONE)) {
            throw new ServiceException(CoErrorCode.CO_DOCUMENT_RECYCLE_NOT_EXISTS);
        }
        // 删除文档
        removeByIds(documentIds);
        // 删除文件信息
        sysFileService.deleteFileByObjIds(documentIds);
        DocCategoryAuthUpsertVo docCategoryAuthUpsertVo = new DocCategoryAuthUpsertVo();
        docCategoryAuthUpsertVo.setObjType(DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        docCategoryAuthUpsertVo.setObjIds(documentIds);
        authorizeService.categoryAuth(docCategoryAuthUpsertVo);
        categoryRelatedService.deleteByDocumentIds(documentIds);
        return BaseResult.ofSuccess();
    }


    /**
     * 我的文档-回收站文档恢复
     *
     * @param documentIds 删除的文档id
     * @return 回收站文档恢复
     */
    public BaseResult<Object> recoveryRecycle(List<Long> documentIds) {
        log.info("recycle documentIds:{}", documentIds);
        List<CoPublicDocument> coDocuments = listByIds(documentIds);
        //判断是否拥有当前分类权限
        Set<Long> categoryIds = categoryRelatedService.getCategoryIdByDocId(documentIds);
        if (!SecurityUtil.getUser().isOrgGeneralManager()
                && !CollUtil.containsAny(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY),
                categoryIds)) {
            return BaseResult.ofFail(CoErrorCode.SOURCE_EXISTS_NO_AUTH_CATEGORY);
        }
        if (!SecurityUtil.getUser().isOrgGeneralManager() && !checkDocsAuth(documentIds)) {
            return BaseResult.ofFail(CoErrorCode.EXISTS_DOCUMENT_NO_AUTH);
        }
        if (!NumberUtil.equals(coDocuments.size(), documentIds.size())
                || coDocuments.stream().anyMatch(
                document -> document.getDocumentType() != NumberConstants.ONE)) {
            throw new ServiceException(CoErrorCode.CO_DOCUMENT_RECYCLE_NOT_EXISTS);
        }
        Map<Long, List<CoPublicDocCategoryRelated>> categoryByDocId = categoryRelatedService.getCategoryByDocId(documentIds);
        Map<Long, CoPublicDocCategory> categoryMap = categoryService.listByIds(categoryIds)
                .stream().collect(Collectors.toMap(CoPublicDocCategory::getCategoryId, p -> p));
        if (MapUtil.isEmpty(categoryMap) || coDocuments.stream().anyMatch(document ->
                CollUtil.isEmpty(categoryByDocId.get(document.getDocumentId()))
                        || CollUtil.isEmpty(MapUtil.valuesOfKeys(categoryMap,
                        categoryByDocId.get(document.getDocumentId()).stream()
                                .map(CoPublicDocCategoryRelated::getCategoryId).iterator())))) {
            return BaseResult.ofFail(CoErrorCode.DOCUMENT_CATEGORY_NOT_EXISTS);
        }
        // 恢复文档
        LambdaUpdateWrapper<CoPublicDocument> updateWrapper = new LambdaUpdateWrapper<CoPublicDocument>()
                .set(CoPublicDocument::getDocumentType, NumberConstants.ZERO)
                .in(CoPublicDocument::getDocumentId, documentIds);
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 新增数据校验
     *
     * @param document 数据参数
     * @return 是否有误
     */
    private BaseResult<Object> checkInsertData(CoPublicDocument document) {
        log.info("checkInsertData document:{}", document);
        //判断是否拥有当前分类权限
        if (CollUtil.isEmpty(document.getCategoryIds())) {
            throw new ServiceException(CoErrorCode.E71706);
        }
        List<Long> categoryIds = document.getCategoryIds();
        if (Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(categoryIds, DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.NO_AUTH_PARENT_CATEGORY);
        }
        categoryService.checkSelAuth(document.getCategoryIds(),
                document.getUserIds(), document.getDeptIds());
        // 判断文件名称是否有重复的
        long count = baseMapper.checkFileName(SecurityUtil.getUser().getOrgId(), categoryIds, document.getDocumentId(), document.getName().trim());
        if (count > 0) {
            return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NAME_EXISTS);
        }

        return BaseResult.ofSuccess();
    }

    public BaseResult<List<SysUserListVo>> creates(Long categoryId) {
        log.info("publicDocument creators categoryId:{}", categoryId);
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY);
        return BaseResult.ofSuccess(baseMapper.creates(user.getOrgId(), Objects.isNull(categoryId)
                ? (user.isOrgGeneralManager() ? null
                : userCategoryIds)
                : CollUtil.toList(categoryId), baseMapper.selectAuthDocIds(user.getOrgId(), user.getUserId(), userCategoryIds)));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchEdit(CoDocBatchEditReqVo vo) {
        log.info("publicDocument batchEdit vo:{}", vo);
        //判断是否拥有当前所选分类的全部权限
        if (Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(vo.getCategoryIds(), DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.CURRENT_SEL_CATEGORY_EXISTS_NOAUTH);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        //判断是否拥有所选文档的至少一个分类权限
        if ((!user.isOrgGeneralManager())) {
            List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY);
            Map<Long, List<CoPublicDocCategoryRelated>> categoryByDocId = categoryRelatedService.getCategoryByDocId(vo.getDocIds());
            categoryByDocId.keySet().forEach(docId -> {
                if (!CollUtil.containsAny(userCategoryIds,
                        categoryByDocId.get(docId).stream().map(CoPublicDocCategoryRelated::getCategoryId).collect(Collectors.toSet()))) {
                    throw new ServiceException(CoErrorCode.DOCUMENT_EXISTS_CATEGORY_NO_AUTH);
                }
            });
            if (Boolean.FALSE.equals(checkDocsAuth(vo.getDocIds()))) {
                return BaseResult.ofFail(CoErrorCode.EXISTS_DOCUMENT_NO_AUTH);
            }
        }
        // 判断分类下文件名称是否有重复的
        List<Long> documentIds = vo.getDocIds();
        // 查询即将被移动的文档
        List<CoPublicDocument> coPublicDocuments = listByIds(documentIds);
        //转成map
        Map<Long, CoPublicDocument> documentMap = coPublicDocuments.stream().collect(Collectors.toMap(CoPublicDocument::getDocumentId, p -> p));
        for (Long docId : documentIds) {
            long count = baseMapper.checkFileName(user.getOrgId(), vo.getCategoryIds(), docId, documentMap.get(docId).getName());
            if (count > 0) {
                return BaseResult.ofFail(CoErrorCode.CO_DOCUMENT_NAME_EXISTS);
            }
        }
        categoryRelatedService.upsertBatch(vo.getDocIds(), vo.getCategoryIds());
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkDoc(CoDocBatchEditReqVo vo) {
        log.info("publicDocument checkDoc vo:{}", vo);
        List<Long> categoryIds = vo.getCategoryIds();
        List<Long> documentIds = vo.getDocIds();
        // 查询即将被移动的文档
        List<CoPublicDocument> coPublicDocuments = listByIds(documentIds);
        //转成map
        Map<Long, CoPublicDocument> documentMap = coPublicDocuments.stream().collect(Collectors.toMap(CoPublicDocument::getDocumentId, p -> p));
        if (CollUtil.isEmpty(coPublicDocuments)) {
            return BaseResult.ofFail(CoErrorCode.CURRENT_SEL_HAVE_DOCUMENT_NOT_EXISTS);
        }
        //查询文档所关联的分类
        List<CoPublicDocCategory> categories = categoryService.listByIds(categoryIds);
        if (CollUtil.isEmpty(categories)) {
            return BaseResult.ofFail(CoErrorCode.CURRENT_SEL_CATEGORY_HAVE_NOT_EXISTS);
        }
        //查询组织所有员工，以部门分组
        Map<Long, List<Long>> userIdMapByDeptIds = userQueryService.getUserIdMapGroupByDeptIds();
        //查询文档原来的权限范围（不包含继承父极权限的文档）
        Map<Long, DocCategoryAuthRespVo> docAuthRespVoMap = authorizeService.selectCategoryAuth(documentIds,
                DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        if (MapUtil.isEmpty(docAuthRespVoMap)) {
            return BaseResult.ofSuccess();
        }
        //查询即将修改的分类的真实权限范围
        DocCategoryAuthRespVo categoryAuthRespVo = categoryService.selectSpecificCategoryAuth(categoryIds).getData();
        if (Objects.isNull(categoryAuthRespVo)) {
            return BaseResult.ofSuccess();
        }
        //获取分类的授权部门
        List<Long> categoryAuthDeptIds = categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
        //分类的授权用户
        Set<Long> categoryAuthUserIds = categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).collect(Collectors.toSet());
        //如果都为空则不校验
        if (CollUtil.isEmpty(categoryAuthUserIds) && CollUtil.isEmpty(categoryAuthDeptIds)) {
            return BaseResult.ofSuccess();
        }
        //如果分类的授权部门不为空，则将其所属部门的员工id也加入到授权用户id中
        if (CollUtil.isNotEmpty(categoryAuthDeptIds)) {
            categoryAuthUserIds.addAll(MapUtil.valuesOfKeys(userIdMapByDeptIds, categoryAuthDeptIds.stream()
                    .iterator()).stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet()));
        }
        //如果分类的可见用户不为空则开始校验
        if (CollUtil.isNotEmpty(categoryAuthUserIds)) {
            StringBuilder sb = new StringBuilder();
            //便利校验每个单独授权的文档
            for (Long docId : docAuthRespVoMap.keySet()) {
                //获取文档的授权范围
                DocCategoryAuthRespVo docAuth = docAuthRespVoMap.get(docId);
                if (Objects.isNull(docAuth)) {
                    continue;
                }

                List<SysUserListVo> users = docAuth.getUsers();
                List<SysDeptListVo> depts = docAuth.getDepts();
                //如果文档的授权范围为空，则不校验
                if (CollUtil.isEmpty(users) && CollUtil.isEmpty(depts)) {
                    continue;
                }
                //获取文档的授权用户id
                Set<Long> userIds = CollUtil.newHashSet();
                if (CollUtil.isNotEmpty(users)) {
                    userIds.addAll(users.stream().map(SysUserListVo::getUserId).toList());
                }
                //如果文档授权部门不为空，则将其所属部门的员工id也加入到授权用户id中
                if (CollUtil.isNotEmpty(depts)) {
                    userIds.addAll(MapUtil.valuesOfKeys(userIdMapByDeptIds, depts.stream().map(SysDeptListVo::getDeptId)
                            .iterator()).stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet()));
                }
                //如果文档的最终可见用户id不为空，则校验是否与分类可见用户id是否有交集
                if (CollUtil.isNotEmpty(userIds)) {
                    if (!CollUtil.containsAny(categoryAuthUserIds, userIds)) {
                        sb.append(documentMap.get(docId).getName()).append(",");
                    }
                }
            }
            if (StrUtil.isNotEmpty(sb.toString())) {
                StringBuilder popMsg = new StringBuilder();
                popMsg.append("文档【").append(sb.deleteCharAt(sb.length() - 1)).append("】");
                return BaseResult.ofFail(PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getCode(),
                        sb + PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getMessage());
            }
        }
        return BaseResult.ofSuccess();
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
        List<CoPublicDocument> manages = this.list(new LambdaQueryWrapper<CoPublicDocument>()
                .in(CoPublicDocument::getDocumentId, ids));
        for (CoPublicDocument info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCode());
            model.setObjId(info.getDocumentId());
            codes.add(model);
        }
        return codes;
    }
}
