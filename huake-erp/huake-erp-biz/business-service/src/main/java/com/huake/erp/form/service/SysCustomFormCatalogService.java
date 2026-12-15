package com.huake.erp.form.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.form.dao.SysCustomFormCatalogMapper;
import com.huake.erp.form.dao.SysCustomFormCatalogTemplateMapper;
import com.huake.erp.form.entity.SysCustomForm;
import com.huake.erp.form.entity.SysCustomFormCatalog;
import com.huake.erp.form.entity.SysCustomFormCatalogTemplate;
import com.huake.erp.form.vo.req.SysCustomFormCatalogPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormCatalogSaveReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogPageRespVo;
import com.huake.erp.model.base.msg.FormErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 自定义表单分类表 Service
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Service
public class SysCustomFormCatalogService extends ServiceImpl<SysCustomFormCatalogMapper, SysCustomFormCatalog> {

    private static final Integer CATALOG_TYPE_SYS = 1;
    private static final Integer CATALOG_TYPE_USER = 0;

    @Resource
    private SysCustomFormService sysCustomFormService;

    @Resource
    private SysCustomFormCatalogTemplateMapper sysCustomFormCatalogTemplateMapper;

    public BaseResult<List<DownListVo>> nameList() {
        Long orgId = SecurityUtil.getCurrentOrgId();
        List<DownListVo> result = baseMapper.selectNameList(orgId).stream()
                .map(item -> new DownListVo(item.getId(), item.getCatalogName()))
                .toList();
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<SysCustomFormCatalogPageRespVo>> page(SysCustomFormCatalogPageReqVo reqVo) {
        Long orgId = SecurityUtil.getCurrentOrgId();
        Page<SysCustomFormCatalogPageRespVo> result = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        result.setOptimizeCountSql(false);
        result = baseMapper.page(result, reqVo, orgId);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<SysCustomFormCatalogDetailRespVo> detail(Long id) {
        if (JHLongUtil.isNullOrZero(id)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NOT_EXIST);
        }
        Long orgId = SecurityUtil.getCurrentOrgId();
        SysCustomFormCatalogDetailRespVo respVo = baseMapper.selectDetail(id, orgId);
        if (Objects.isNull(respVo)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NOT_EXIST);
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 同时查询系统内置分类与租户分类，供申请链路回填分类名称。
     */
    public List<SysCustomFormCatalog> listAllByIds(Collection<Long> ids, Long orgId) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(distinctIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectAllByIds(orgId, distinctIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(SysCustomFormCatalogSaveReqVo reqVo) {
        Long orgId = SecurityUtil.getCurrentOrgId();
        Long id = reqVo.getId();
        String catalogName = StringUtils.trim(reqVo.getCatalogName());
        String catalogNameEn = StringUtils.trim(reqVo.getCatalogNameEn());

        if (JHLongUtil.isNullOrZero(id)) {
            BaseResult<Object> validateResult = validateDuplicate(null, catalogName, catalogNameEn, orgId);
            if (Objects.nonNull(validateResult)) {
                return validateResult;
            }

            SysCustomFormCatalog catalog = new SysCustomFormCatalog();
            catalog.setCatalogName(catalogName);
            catalog.setCatalogNameEn(catalogNameEn);
            catalog.setIsSys(CATALOG_TYPE_USER);
            catalog.setOrgId(orgId);
            save(catalog);
            return BaseResult.ofSuccess();
        }

        if (Objects.nonNull(getTemplateCatalog(id))) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_MODIFY);
        }

        SysCustomFormCatalog catalog = getOne(new LambdaQueryWrapper<SysCustomFormCatalog>()
                .eq(SysCustomFormCatalog::getId, id)
                .eq(SysCustomFormCatalog::getOrgId, orgId));
        if (Objects.isNull(catalog)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NOT_EXIST);
        }
        if (Objects.equals(catalog.getIsSys(), CATALOG_TYPE_SYS)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_MODIFY);
        }

        BaseResult<Object> validateResult = validateDuplicate(id, catalogName, catalogNameEn, orgId);
        if (Objects.nonNull(validateResult)) {
            return validateResult;
        }

        catalog.setCatalogName(catalogName);
        catalog.setCatalogNameEn(catalogNameEn);
        catalog.setIsSys(CATALOG_TYPE_USER);
        updateById(catalog);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        BaseResult<Object> checkResult = checkDelete(ids);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        List<Long> distinctIds = normalizeDeleteIds(ids);
        removeByIds(distinctIds);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkDelete(List<Long> ids) {
        List<Long> distinctIds = normalizeDeleteIds(ids);
        if (CollUtil.isEmpty(distinctIds)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_DELETE_IDS_EMPTY);
        }
        Long orgId = SecurityUtil.getCurrentOrgId();
        BaseResult<Object> validateResult = validateDeleteCatalogs(distinctIds, orgId);
        return Objects.nonNull(validateResult) ? validateResult : BaseResult.ofSuccess();
    }

    public boolean existsCatalog(Long id, Long orgId) {
        if (JHLongUtil.isNullOrZero(id)) {
            return false;
        }
        if (Objects.nonNull(getTemplateCatalog(id))) {
            return true;
        }
        return count(new LambdaQueryWrapper<SysCustomFormCatalog>()
                .eq(SysCustomFormCatalog::getId, id)
                .eq(SysCustomFormCatalog::getOrgId, orgId)) > 0;
    }

    private BaseResult<Object> validateDuplicate(Long id, String catalogName, String catalogNameEn, Long orgId) {
        long templateNameCount = sysCustomFormCatalogTemplateMapper.selectCount(new LambdaQueryWrapper<SysCustomFormCatalogTemplate>()
                .eq(SysCustomFormCatalogTemplate::getDeleteFlag, 0)
                .eq(SysCustomFormCatalogTemplate::getCatalogName, catalogName));
        if (templateNameCount > 0) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NAME_REPEAT);
        }

        long nameCount = count(new LambdaQueryWrapper<SysCustomFormCatalog>()
                .eq(SysCustomFormCatalog::getCatalogName, catalogName)
                .eq(SysCustomFormCatalog::getOrgId, orgId)
                .ne(Objects.nonNull(id), SysCustomFormCatalog::getId, id));
        if (nameCount > 0) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NAME_REPEAT);
        }
        return null;
    }

    private List<Long> normalizeDeleteIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private BaseResult<Object> validateDeleteCatalogs(List<Long> distinctIds, Long orgId) {
        if (hasTemplateCatalog(distinctIds)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_DELETE);
        }

        List<SysCustomFormCatalog> catalogs = list(new LambdaQueryWrapper<SysCustomFormCatalog>()
                .in(SysCustomFormCatalog::getId, distinctIds)
                .eq(SysCustomFormCatalog::getOrgId, orgId));
        if (catalogs.size() != distinctIds.size()) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NOT_EXIST);
        }
        if (catalogs.stream().anyMatch(item -> Objects.equals(item.getIsSys(), CATALOG_TYPE_SYS))) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_DELETE);
        }

        long usedCount = sysCustomFormService.count(new LambdaQueryWrapper<SysCustomForm>()
                .in(SysCustomForm::getCatalogId, distinctIds)
                .eq(SysCustomForm::getOrgId, orgId));
        if (usedCount > 0) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_USED_CAN_NOT_DELETE);
        }
        return null;
    }

    private SysCustomFormCatalogTemplate getTemplateCatalog(Long id) {
        return sysCustomFormCatalogTemplateMapper.selectOne(
                new LambdaQueryWrapper<SysCustomFormCatalogTemplate>()
                        .eq(SysCustomFormCatalogTemplate::getId, id)
                        .eq(SysCustomFormCatalogTemplate::getDeleteFlag, 0));
    }

    private boolean hasTemplateCatalog(List<Long> ids) {
        return sysCustomFormCatalogTemplateMapper.selectCount(new LambdaQueryWrapper<SysCustomFormCatalogTemplate>()
                .in(SysCustomFormCatalogTemplate::getId, ids)
                .eq(SysCustomFormCatalogTemplate::getDeleteFlag, 0)) > 0;
    }

}
