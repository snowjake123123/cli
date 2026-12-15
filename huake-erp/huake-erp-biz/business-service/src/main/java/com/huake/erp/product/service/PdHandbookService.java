package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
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
import com.huake.erp.model.base.enums.SortTypeEnum;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.DocCategoryAuthUpsertVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.product.dao.PdHandbookMapper;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.product.entity.PdHandbookCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.vo.req.PdHandbookMoveReqVo;
import com.huake.erp.product.vo.req.PdHandbookReqVo;
import com.huake.erp.product.vo.req.PdHandbookVo;
import com.huake.erp.product.vo.resp.PdHandbookPageExtVo;
import com.huake.erp.product.vo.resp.PdHandbookPageVo;
import com.huake.erp.product.vo.resp.PdHandbookRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品手册业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.PD_HANDBOOK})
public class PdHandbookService extends ServiceImpl<PdHandbookMapper, PdHandbook> implements IFileObjService {

    /**
     * 文件服务
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    /**
     * 产品手册分类服务
     */
    @Resource
    private PdHandbookCategoryService handbookCategoryService;
    /**
     * 产品分类服务
     */
    @Resource
    private ProductCategoryService productCategoryService;
    /**
     * 授权服务
     */
    @Resource
    private DocCategoryAuthorizeService categoryAuthService;

    /**
     * 编码规则生成服务
     */
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 新增产品手册
     *
     * @param handbookVo 产品手册
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(PdHandbookVo handbookVo, Long pdId) {
        long id = IdWorker.getId();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_HANDBOOK, BizSourceBillTypeEnum.PD_HANDBOOK,
                id, handbookVo.getFileCode(), null, null);
        handbookVo.setFileCode(codeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
        verifyParam(null, handbookVo);
        BizFileReq fileReq = handbookVo.getFileReq();
        if (fileReq == null || CollUtil.isEmpty(fileReq.getAddFileList()) || fileReq.getAddFileList().size() != 1) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_ONLY_SUPPORTED_SINGLE_FILE);
        }
        PdHandbook handbook = new PdHandbook();
        BeanUtils.copyProperties(handbookVo, handbook);
        handbook.setId(id);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        handbook.setCreateName(user.getRealName());
        handbook.setOrgId(user.getOrgId());
        handbook.setTenantId(user.getTenantId());
        // 保存产品手册+产品 和文件关系
        saveHandBookAndPdFileRelated(handbookVo, pdId, fileReq, handbook);
        // 关联文件
        List<BizFileResp> fullFileByObjIdAndObjType = fileRelatedSearchService.getFullFileByObjIdAndObjType(handbook.getId(),
                FileObjTypeEnum.PD_HANDBOOK.getObjType());
        if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
            handbook.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
        }
        // 保存产品手册
        save(handbook);
        // 分类关系
        handbookCategoryService.insert(handbook.getId(), handbookVo.getCategoryIds());
        // 授权信息
        buildAuthInfo(handbookVo, handbook);

        return BaseResult.ofSuccess();
    }


    /**
     * 保存产品手册+产品 和文件关系
     *
     * @param handbookVo 产品手册
     * @param pdId       产品id
     * @param fileReq    上传文件信息
     * @param handbook   产品手册
     */
    private void saveHandBookAndPdFileRelated(PdHandbookVo handbookVo, Long pdId, BizFileReq fileReq, PdHandbook handbook) {
        List<BizFileReq> fileReqList = new ArrayList<>();
        List<SysFileRelated> addFileList = fileReq.getAddFileList();
        for (SysFileRelated fileRelated : addFileList) {
            fileRelated.setBizType(handbookVo.getBizType());
            fileRelated.setAuxId(handbookVo.getFileTypeId());
            fileRelated.setAuxName(handbookVo.getFileTypeName());
            fileRelated.setObjId(handbook.getId());
            fileRelated.setObjType(FileObjTypeEnum.PD_HANDBOOK.getObjType());
        }
        fileReq.setObjId(handbook.getId());
        fileReq.setObjType(FileObjTypeEnum.PD_HANDBOOK.getObjType());
        fileReqList.add(fileReq);
        if (pdId != null) {
            // 产品和附件的关系
            BizFileReq pdFileReq = BeanUtil.copyProperties(fileReq, BizFileReq.class);
            List<SysFileRelated> fileRelatedList = BeanUtil.copyToList(addFileList, SysFileRelated.class);
            for (SysFileRelated fileRelated : fileRelatedList) {
                fileRelated.setBizType(handbookVo.getBizType());
                fileRelated.setObjId(pdId);
                fileRelated.setObjType(FileObjTypeEnum.RELEVANT_FILE.getObjType());
                fileRelated.setBizType(handbookVo.getBizType());
            }
            pdFileReq.setObjId(pdId);
            pdFileReq.setObjType(FileObjTypeEnum.RELEVANT_FILE.getObjType());
            pdFileReq.setAddFileList(fileRelatedList);
            fileReqList.add(pdFileReq);
        }
        sysFileService.updateFileRelated(fileReqList, handbook.getId());
    }

    /**
     * 构建授权信息
     *
     * @param handbookVo 手册请求对象
     * @param handbook   手册实体对象
     */
    private void buildAuthInfo(PdHandbookVo handbookVo, PdHandbook handbook) {
        DocCategoryAuthUpsertVo upsertVo = new DocCategoryAuthUpsertVo();
        upsertVo.setObjIds(Collections.singletonList(handbook.getId()));
        upsertVo.setObjType(DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK.getType());
        upsertVo.setUserIds(handbookVo.getUserIds());
        upsertVo.setDeptIds(handbookVo.getDeptIds());
        categoryAuthService.categoryAuth(upsertVo);
    }

    private void verifyParam(Long id, PdHandbookVo handbookVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long countName = baseMapper.verifyHbFileName(handbookVo, user.getOrgId(), id);
        if (!NumberConstants.LONG_ZERO.equals(countName)) {
            throw new ServiceException(ProductErrorCode.PD_HANDBOOK_FILE_NAME_EXIST);
        }
        LambdaQueryWrapper<PdHandbook> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PdHandbook::getOrgId, user.getOrgId())
                .eq(PdHandbook::getFileCode, handbookVo.getFileCode());
        if (ObjectUtil.isNotNull(id)) {
            wrapper.ne(PdHandbook::getId, id);
        }
    }

    /**
     * 删除
     *
     * @param ids 主键集合
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_FILE_TO_DELETE);
        }

        // 删除文件进入回收站
        update(new LambdaUpdateWrapper<PdHandbook>()
                .in(PdHandbook::getId, ids)
                .set(PdHandbook::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        return BaseResult.ofSuccess();
    }

    /**
     * 编辑
     *
     * @param id         产品手册id
     * @param handbookVo 产品手册
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, PdHandbookVo handbookVo) {
        PdHandbook handbook = getById(id);
        if (ObjectUtil.isNull(handbook)) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_DATA_NOT_EXIST);
        }
        Boolean isAuth = categoryAuthService.checkCateGoryAuth(handbookVo.getCategoryIds(),
                DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (Boolean.FALSE.equals(isAuth)) {
            throw new ServiceException(ProductErrorCode.PD_HANDBOOK_SELECT_CATEGORY_NOT_AUTH);
        }
        verifyParam(id, handbookVo);
        // 更新产品手册信息
        PdHandbook newHandBook = new PdHandbook();
        BeanUtils.copyProperties(handbookVo, newHandBook);
        newHandBook.setId(id);
        newHandBook.setRelatedId(handbookVo.getRelatedId());
        updateById(newHandBook);
        //附件处理
        sysFileService.updateFileRelated(handbookVo.getFileReq(), handbook.getId());
        // 关联文件
        List<BizFileResp> fullFileByObjIdAndObjType = fileRelatedSearchService.getFullFileByObjIdAndObjType(handbook.getId(),
                FileObjTypeEnum.PD_HANDBOOK.getObjType());
        if (CollUtil.isNotEmpty(fullFileByObjIdAndObjType)) {
            handbook.setRelatedId(fullFileByObjIdAndObjType.get(0).getRelatedId());
        }
        // 更新分类信息
        handbookCategoryService.update(id, handbookVo.getCategoryIds());
        // 更新授权信息
        buildAuthInfo(handbookVo, newHandBook);

        return BaseResult.ofSuccess();
    }

    /**
     * 分页查询
     *
     * @param reqVo 分页查询参数
     * @return 结果
     */
    public BaseResult<PdHandbookPageExtVo> listPage(PdHandbookReqVo reqVo) {
        RecordTimeUtil.task("产品手册分页加载");
        Page<PdHandbookPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        PdHandbookPageExtVo extVo = new PdHandbookPageExtVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取有权限分类id
        RecordTimeUtil.start("查询分类id列表");
        List<Long> authCategoryIds = categoryAuthService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (!user.isOrgGeneralManager() && CollUtil.isEmpty(authCategoryIds)) {
            return BaseResult.ofSuccess(extVo);
        }
        if (ObjectUtil.isNotNull(reqVo.getCategoryId())) {
            reqVo.setCategoryIds(getAuthCategoryIds(reqVo, authCategoryIds, user));
        } else {
            if (!user.isOrgGeneralManager()) {
                reqVo.setCategoryIds(authCategoryIds);
            }
        }
        RecordTimeUtil.stop();
        if (!user.isOrgGeneralManager()) {
            List<CurrUserDeptRespVo> deptList = user.getDeptList();
            List<Long> deptOrUserIds = deptList.stream().map(CurrUserDeptRespVo::getDeptId).collect(Collectors.toList());
            deptOrUserIds.add(user.getUserId());
            reqVo.setDeptOrUserIds(deptOrUserIds);
        }
        // 设置时间
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setSortMark(SortTypeEnum.getDescByCode(Integer.valueOf(reqVo.getSortMark())));
        RecordTimeUtil.start("查询产品手册");
        Page<PdHandbookPageVo> iPage = baseMapper.listPage(page, reqVo);
        RecordTimeUtil.stop();

        List<PdHandbookPageVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 获取文件信息
            List<Long> relatedIds = records.stream().map(PdHandbookPageVo::getRelatedId).toList();
            Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(relatedIds);

            // 获取关联产品分类
            List<Long> handbookIds = records.stream().map(PdHandbookPageVo::getId).distinct().toList();
            List<PdHandbookCategory> pdHandbookCategories = handbookCategoryService.listByHandBookIds(handbookIds, SecurityUtil.getUser().getOrgId());
            Map<Long, List<PdHandbookCategory>> categoryMap = pdHandbookCategories.stream().collect(Collectors.groupingBy(PdHandbookCategory::getHandbookId));

            records.forEach(record -> {
                if (fileRelatedIdMap.containsKey(record.getRelatedId())) {
                    SysFileRelated fileRelated = fileRelatedIdMap.get(record.getRelatedId());
                    record.setFilePath(fileRelated.getFilePath());
                    record.setFileSize(fileRelated.getFileSize());
                    record.setFileRealName(fileRelated.getFileName());
                    record.setFileId(fileRelated.getFileId());
                    record.setFileExt(fileRelated.getFileExt());
                }

                if (categoryMap.containsKey(record.getId())) {
                    List<PdHandbookCategory> pdHandbookCategories1 = categoryMap.get(record.getId());
                    String collect1 = pdHandbookCategories1.stream()
                            .map(PdHandbookCategory::getCategoryName).distinct()
                            .collect(Collectors.joining(","));
                    record.setCategoryName(collect1);
                }
            });
        }

        // 构建响应对象
        RecordTimeUtil.start("构建响应对象");
        extVo.setTotal(iPage.getTotal());
        extVo.setSize(iPage.getSize());
        extVo.setCurrent(iPage.getCurrent());
        extVo.setHandbookPageVos(records);
        // 处理查询结果（拼接授权部门名称，授权员工名称）
        queryResultHandle(records, extVo, user);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(extVo);
    }


    public BaseResult<List<DownListVo>> pageCategoryFunnel(Long categoryId) {
        List<DownListVo> subCategories = productCategoryService.getSubCategories(categoryId);
        ProductCategory category = productCategoryService.getById(categoryId);
        if (ObjectUtil.isNotNull(category)) {
            subCategories.add(0, new DownListVo(category.getCategoryId(), category.getCategoryCnName()));
        }
        return BaseResult.ofSuccess(subCategories);
    }

    /**
     * 获取有权限的分类id集合
     *
     * @param reqVo 请求参数
     * @return 有权限的分类id集合
     */
    @Nullable
    private List<Long> getAuthCategoryIds(PdHandbookReqVo reqVo, List<Long> authCategoryIds, SecurityUserInfo user) {
        if (Boolean.TRUE.equals(reqVo.getIsAllCategory())) {
            // 当前选择节点下所有子节点id集合
            List<Long> categoryIds = productCategoryService.getParentAndSonIdByCategoryId(reqVo.getCategoryId());
            if (user.isOrgGeneralManager()) {
                authCategoryIds = categoryIds;
            } else {
                authCategoryIds = categoryIds.stream().filter(authCategoryIds::contains).toList();
            }
        } else {
            authCategoryIds = Collections.singletonList(reqVo.getCategoryId());
        }
        return authCategoryIds;
    }

    /**
     * 处理查询结果集
     *
     * @param records 查询结果集
     * @param extVo   响应结果集
     * @param user
     */
    private void queryResultHandle(List<PdHandbookPageVo> records, PdHandbookPageExtVo extVo, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(records)) {
            Map<Long, String> createMap = records.stream().collect(Collectors.toMap(PdHandbookPageVo::getCreateBy,
                    PdHandbookPageVo::getCreateName, (v1, v2) -> v1));
            extVo.setCreateByMap(createMap);
            List<Long> handbookIds = records.stream().map(PdHandbookPageVo::getId).toList();
            Map<Long, DocCategoryAuthRespVo> authRespMap = categoryAuthService
                    .selectCategoryAuth(handbookIds, DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK.getType());
            String all = i18nConverter.convertConstant(CommonConstants.ALL, UserLocaleContextHolder.getLocale());
            records.forEach(i -> {
                DocCategoryAuthRespVo categoryAuthRespVo = authRespMap.get(i.getId());
                if (ObjectUtil.isNull(categoryAuthRespVo)) {
                    i.setAuthDeptName(all);
                    i.setAuthUserName(all);
                }
                if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getDepts())) {
                    String authDeptName = String.join(",",
                            categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptName).toList());
                    i.setAuthDeptName(authDeptName);
                }
                if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getUsers())) {
                    String authUserName = String.join(",",
                            categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getRealName).toList());
                    i.setAuthUserName(authUserName);
                }
            });
        }
    }

    /**
     * 恢复回收站
     *
     * @param ids 主键集合
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> recover(List<Long> ids) {
        // 校验数据是否有误
        ErrorCodeModel errorCodeModel = checkRecover(ids);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        update(new LambdaUpdateWrapper<PdHandbook>()
                .in(PdHandbook::getId, ids)
                .set(PdHandbook::getStatus, BpStatusTypeEnum.ENABLE.getVal()));
        return BaseResult.ofSuccess();
    }

    /**
     * 清空回收站
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> empty() {
        // 查询回收站内所有数据
        List<PdHandbook> pdHandbooks = list(new LambdaQueryWrapper<PdHandbook>()
                .eq(PdHandbook::getStatus, BpStatusTypeEnum.RECYCLE_BIN.getVal()));
        if (CollUtil.isNotEmpty(pdHandbooks)) {
            List<Long> handbookIds = pdHandbooks.stream().map(PdHandbook::getId).toList();
            baseMapper.deleteByIds(handbookIds);
            // 删除文件关联关系
            List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(handbookIds, FileObjTypeEnum.PD_HANDBOOK.getObjType());
            List<Long> relatedIds = fileResps.stream().map(BizFileResp::getRelatedId).toList();
            sysFileService.updateFileRelated(new BizFileReq().withDeleteRelatedIdList(relatedIds).withObjType(FileObjTypeEnum.PD_HANDBOOK.getObjType()));
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询分类下产品手册数量
     *
     * @param categoryId 分类id
     * @return 数量
     */
    public long selectCountByCategoryId(Long categoryId) {
        // 获取被授权的手册id
        List<Long> authIds = categoryAuthService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK);
        return baseMapper.selectCountByCategoryId(categoryId, authIds);
    }

    /**
     * 根据id查询
     *
     * @param id 产品手册id
     * @return 产品手册基础信息
     */
    public BaseResult<PdHandbookRespVo> findById(Long id) {
        PdHandbook handbook = getById(id);
        if (ObjectUtil.isNull(handbook) || !Objects.equals(handbook.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_DATA_NOT_EXIST);
        }
        List<PdHandbookCategory> categoryList = handbookCategoryService
                .list(new LambdaQueryWrapper<PdHandbookCategory>().eq(PdHandbookCategory::getHandbookId, id));
        PdHandbookRespVo handbookRespVo = new PdHandbookRespVo();
        BeanUtils.copyProperties(handbook, handbookRespVo);
        handbookRespVo.setCategoryList(categoryList);
        //获取文件信息
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.PD_HANDBOOK.getObjType());
        handbookRespVo.setFileRealName(CollUtil.isNotEmpty(fileResps) ? fileResps.get(0).getFileRealName() : "");
        handbookRespVo.setFileResp(fileResps);
        DocCategoryAuthRespVo categoryAuthRespVo =
                categoryAuthService.selectCategoryAuth(id, DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK.getType());
        if (ObjectUtil.isNotNull(categoryAuthRespVo)) {
            handbookRespVo.setAuthDeptIds(categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            handbookRespVo.setAuthUserIds(categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            handbookRespVo.setUsers(categoryAuthRespVo.getUsers());
            handbookRespVo.setDepts(categoryAuthRespVo.getDepts());
        }
        return BaseResult.ofSuccess(handbookRespVo);
    }

    /**
     * 移动手册
     *
     * @param reqVo 请求参数
     * @return 是否成功
     */
    public BaseResult<Object> batchMove(PdHandbookMoveReqVo reqVo) {
        // 删除原分类关系
        handbookCategoryService.remove(new LambdaQueryWrapper<PdHandbookCategory>()
                .eq(PdHandbookCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(PdHandbookCategory::getHandbookId, reqVo.getIds()));
        // 添加新分类关系
        handbookCategoryService.batchInsert(reqVo.getIds(), reqVo.getCategoryId());
        return BaseResult.ofSuccess();
    }

    public DocCategoryAuthRespVo getDocCategoryAuthRespVo(Long id) {
        DocCategoryAuthRespVo categoryAuthRespVo = categoryAuthService
                .selectCategoryAuth(id, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        if (ObjectUtil.isNull(categoryAuthRespVo)) {
            ProductCategory pdCategory = productCategoryService.getById(id);
            if (!NumberConstants.LONG_ZERO.equals(pdCategory.getParentId())) {
                return getDocCategoryAuthRespVo(pdCategory.getParentId());
            }
        }
        return categoryAuthRespVo;
    }

    /**
     * 校验权限
     *
     * @param reqVo 请求参数
     * @return 错误信息
     */
    public BaseResult<Object> verifyAuth(PdHandbookMoveReqVo reqVo) {
        Boolean isAuth = categoryAuthService.checkCateGoryAuth(Collections.singletonList(reqVo.getCategoryId()),
                DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (Boolean.FALSE.equals(isAuth)) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_CATEGORY_NOT_AUTH);
        }
        // 获取移动后的分类权限
        StringBuilder sb = new StringBuilder();
        if (!NumberConstants.LONG_ZERO.equals(reqVo.getCategoryId())) {
            DocCategoryAuthRespVo categoryAuthRespVo = getDocCategoryAuthRespVo(reqVo.getCategoryId());
            if (ObjectUtil.isNotNull(categoryAuthRespVo)) {
                List<Long> authDeptIds = categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
                List<Long> authUserIds = categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList();
                // 获取移动之后不可见的手册信息
                List<PdHandbook> pdHandbooks = listByIds(reqVo.getIds());
                Map<Long, PdHandbook> handbookMap = pdHandbooks.stream()
                        .collect(Collectors.toMap(PdHandbook::getId, Function.identity()));
                Map<Long, DocCategoryAuthRespVo> handbookAuthMap = categoryAuthService
                        .selectCategoryAuth(reqVo.getIds(), DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK.getType());
                handbookAuthMap.forEach((k, v) -> {
                    List<Long> deptIds = v.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
                    List<Long> userIds = v.getUsers().stream().map(SysUserListVo::getUserId).toList();
                    if (!CollUtil.containsAny(authDeptIds, deptIds) && !CollUtil.containsAny(authUserIds, userIds)) {
                        sb.append("[").append(handbookMap.get(k).getFileCode()).append("] ");
                    }
                });
                if (CharSequenceUtil.isNotBlank(sb.toString())) {
                    return BaseResult.ofFail(ProductErrorCode.THE_MANUAL_WILL_NOT_BE_VISIBLE, sb);
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 根据分类id集合获取分类下所有变更过权限的产品手册集合
     *
     * @param categoryIds 分类id集合
     * @param orgId       组织id
     * @return 产品手册id集合
     */
    public List<PdHandbook> listAlteredHandbookByCategoryIds(List<Long> categoryIds, Long orgId) {
        return baseMapper.listAlteredHandbookByCategoryIds(categoryIds, orgId);
    }

    /**
     * 产品手册恢复数据校验
     * 恢复的数据中存在相同名称的文件名
     * 正常列表中存在相同文件的文件名
     *
     * @param ids 产品手册
     * @return 是否有误
     */
    private ErrorCodeModel checkRecover(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<PdHandbook> pdHandbooks = listByIds(ids);
        if (CollUtil.isEmpty(pdHandbooks)) {
            return ProductErrorCode.PD_HANDBOOK_SELECT_DATA_NOT_EXIST;
        }

        // 获取分类id集合
        List<PdHandbookCategory> pdHandbookCategories =
                handbookCategoryService.listByHandBookIds(ids, user.getOrgId());
        Map<Long, List<PdHandbookCategory>> categoryMap =
                pdHandbookCategories.stream().collect(Collectors.groupingBy(PdHandbookCategory::getCategoryId));
        // 回收站中的名称是否存在重复名称数据
        for (Map.Entry<Long, List<PdHandbookCategory>> entry : categoryMap.entrySet()) {
            List<Long> handbookIds = entry.getValue().stream().map(PdHandbookCategory::getHandbookId).toList();
            Map<String, Long> nameMap = pdHandbooks.stream()
                    .filter(pdHandbook -> handbookIds.contains(pdHandbook.getId()))
                    .collect(Collectors.groupingBy(PdHandbook::getFileName, Collectors.counting()));
            // 回收站中存在重复文件名 (需要再同类下)
            if (nameMap.entrySet().stream().anyMatch(entryName ->
                    entryName.getValue().compareTo(NumberConstants.LONG_ONE) > NumberConstants.ZERO)) {
                return ProductErrorCode.PD_HANDBOOK_FILE_NAME_EXIST;
            }
        }

        // 判断已有的数据中是否存在文件名 (需要再同类下)  目一个一个产品手册循环再数据库中获取是否存在重复名称的手册
        Map<Long, List<PdHandbookCategory>> handbookMap = pdHandbookCategories.stream()
                .collect(Collectors.groupingBy(PdHandbookCategory::getHandbookId));
        for (PdHandbook pdHandbook : pdHandbooks) {
            List<Long> categoryIds = handbookMap.get(pdHandbook.getId())
                    .stream().map(PdHandbookCategory::getCategoryId).toList();
            PdHandbookVo handbookVo = new PdHandbookVo();
            handbookVo.setCategoryIds(categoryIds);
            handbookVo.setFileName(pdHandbook.getFileName());
            Long countName = baseMapper.verifyHbFileName(handbookVo, user.getOrgId(), pdHandbook.getId());
            if (countName.compareTo(NumberConstants.LONG_ZERO) > NumberConstants.ZERO) {
                return ProductErrorCode.PD_HANDBOOK_FILE_NAME_EXIST;
            }
        }
        return null;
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
        List<PdHandbook> manages = this.list(new LambdaQueryWrapper<PdHandbook>()
                .in(PdHandbook::getId, ids));
        for (PdHandbook info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getFileCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }
}
