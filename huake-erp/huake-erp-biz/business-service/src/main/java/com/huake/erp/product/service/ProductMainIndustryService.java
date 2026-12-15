package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.service.CrmBaseIndustryService;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.dao.ProductMainIndustryMapper;
import com.huake.erp.product.entity.ProductIndustryCategory;
import com.huake.erp.product.entity.ProductIndustryCategoryRelation;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.vo.req.MainIndustryAddVo;
import com.huake.erp.product.vo.req.MainIndustryEditDataVo;
import com.huake.erp.product.vo.req.MainIndustryEditReqVo;
import com.huake.erp.product.vo.req.ProductIndustryPageVo;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import com.huake.erp.product.vo.resp.ProductIndustryDetailRespVo;
import com.huake.erp.product.vo.resp.ProductIndustryDownListVo;
import com.huake.erp.product.vo.resp.ProductIndustryPageRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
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
 * 主营行业表 服务实现类
 *
 * @author jiangzc
 * @since 2023-02-14
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.MAIN_INDUSTRY})
public class ProductMainIndustryService extends ServiceImpl<ProductMainIndustryMapper, ProductMainIndustry> implements IFileObjService {

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService fileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private ProductIndustryCategoryService categoryService;

    @Resource
    private ProductIndustryCategoryRelationService categoryRelationService;

    @Resource
    private CrmBaseIndustryService crmBaseIndustryService;

    @Resource
    private CrmCustomerEsService crmCustomerEsService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 主营行业分页
     *
     * @return 返回主营行业分页数据
     */
    public BaseResult<Page<ProductIndustryPageRespVo>> pageIndustry(ProductIndustryPageVo industryPageVo) {
        BaseResult<ProductCategoryVo> detail = categoryService.getCategoryDetailById(industryPageVo.getCategoryId());
        if (detail.getData() == null && industryPageVo.getCategoryId() != 0) {
            return BaseResult.ofFail(ProductErrorCode.NOT_EXIST);
        }
        if (ObjectUtil.isNotNull(industryPageVo.getCreateTimeEnd())) {
            industryPageVo.setCreateTimeEnd(DateUtil.endOfDay(industryPageVo.getCreateTimeEnd()));
        }
        Page<ProductIndustryPageRespVo> page = new Page<>(industryPageVo.getPageNum(), industryPageVo.getPageSize());
        if (!NumberConstants.LONG_ZERO.equals(industryPageVo.getCategoryId())) {
            Set<Long> categoryIds = new HashSet<>();
            categoryIds.add(industryPageVo.getCategoryId());
            if (Boolean.TRUE.equals(industryPageVo.getIsAllCategory())) {
                //查询所选分类下所有子节点id集合
                categoryIds.addAll(baseMapper.selectSubset(industryPageVo.getCategoryId(),
                        SecurityUtil.getUser().getOrgId(),
                        SecurityUtil.getUser().getTenantId()));
            }
            // 获取节点下所有主营行业id
            List<ProductIndustryCategoryRelation> categoryRelations = categoryRelationService
                    .list(new LambdaQueryWrapper<ProductIndustryCategoryRelation>()
                            .in(ProductIndustryCategoryRelation::getCategoryId, categoryIds));
            Set<Long> industryIds = categoryRelations.stream()
                    .map(ProductIndustryCategoryRelation::getIndustryId).collect(Collectors.toSet());
            if (CollUtil.isEmpty(industryIds)) {
                return BaseResult.ofSuccess(page);
            }
            industryPageVo.setIndustryIds(industryIds);
        }
        industryPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<ProductIndustryPageRespVo> iPage = baseMapper.pageIndustry(industryPageVo, page);
        dealIndustryScheme(iPage);
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<List<DownListVo>> pageCategoryFunnel(Long categoryId) {
        // 查询当前分类的子分类
        List<DownListVo> subCategories = categoryService.getSubCategories(categoryId);
        ProductIndustryCategory industryCategory = categoryService.getById(categoryId);
        if (ObjectUtil.isNotNull(industryCategory)) {
            subCategories.add(0, new DownListVo(industryCategory.getCategoryId(), industryCategory.getCategoryCnName()));
        }
        return BaseResult.ofSuccess(subCategories);
    }

    private void dealIndustryScheme(Page<ProductIndustryPageRespVo> iPage) {
        List<ProductIndustryPageRespVo> pageRecords = iPage.getRecords();
        if (CollUtil.isEmpty(pageRecords)) {
            return;
        }
        List<Long> industryIds = pageRecords.stream().map(ProductIndustryPageRespVo::getIndustryId).toList();
        Map<Long, List<BizFileResp>> fileMap =
                fileRelatedSearchService.getFullFileMapByObjId(industryIds, FileObjTypeEnum.MAIN_INDUSTRY.getObjType());
        for (ProductIndustryPageRespVo pageRecord : pageRecords) {
            List<BizFileResp> fileResps = fileMap.get(pageRecord.getIndustryId());
            if (CollUtil.isNotEmpty(fileResps)) {
                for (BizFileResp fileResp : fileResps) {
                    if (fileResp.getRelatedId().equals(pageRecord.getCnRelatedId())) {
                        pageRecord.setApplicationScheme(fileResp.getObjFileName());
                        pageRecord.setFilePath(fileResp.getFilePath());
                        pageRecord.setFileRealName(fileResp.getFileRealName());
                        pageRecord.setFileSize(fileResp.getFileSize());
                        pageRecord.setFileExt(fileResp.getFileExt());
                        pageRecord.setFileId(fileResp.getFileId());
                    }
                    if (fileResp.getRelatedId().equals(pageRecord.getEnRelatedId())) {
                        pageRecord.setEnApplicationScheme(fileResp.getObjFileName());
                        pageRecord.setEnFilePath(fileResp.getFilePath());
                        pageRecord.setEnFileRealName(fileResp.getFileRealName());
                        pageRecord.setEnFileSize(fileResp.getFileSize());
                        pageRecord.setEnFileExt(fileResp.getFileExt());
                        pageRecord.setEnFileId(fileResp.getFileId());
                    }
                }
            }
        }
    }

    /**
     * 新增行业分类
     *
     * @param addVo 行业分类信息
     * @return 新增新增行业分类的个数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> addIndustry(MainIndustryAddVo addVo) {
        //重名校验
        List<ProductIndustryCategoryRelation> relations = categoryRelationService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<ProductIndustryCategoryRelation>()
                        .in(ProductIndustryCategoryRelation::getCategoryId, addVo.getCategoryIds()));
        if (CollUtil.isNotEmpty(relations)) {
            List<Long> industryIds = relations.stream()
                    .map(ProductIndustryCategoryRelation::getIndustryId).toList();
            Long sameNameNum = baseMapper.selectCount(new LambdaQueryWrapper<ProductMainIndustry>()
                    .eq(ProductMainIndustry::getName, addVo.getName())
                    .in(ProductMainIndustry::getIndustryId, industryIds));
            if (sameNameNum > 0) {
                return BaseResult.ofFail(ProductErrorCode.MAIN_INDUSTRY_NAME_EXIST);
            }
        }
        long industryId = IdWorker.getId();
        ProductMainIndustry mainIndustry = new ProductMainIndustry();
        BeanUtils.copyProperties(addVo, mainIndustry);
        mainIndustry.setIndustryId(industryId);
        SecurityUserInfo user = SecurityUtil.getUser();

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.MAIN_INDUSTRY, BizSourceBillTypeEnum.MAIN_INDUSTRY,
                industryId, addVo.getIndustryCode(), user.getOrgId(), user.getTenantId());
        mainIndustry.setIndustryCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        mainIndustry.setOrgId(user.getOrgId());

        // 获取对应单据附件信息
        BizFileReq fileReq = addVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(industryId);
            sysFileService.updateFileRelated(fileReq);
        }
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjIdAndObjType(industryId, FileObjTypeEnum.MAIN_INDUSTRY.getObjType());
        if (CollUtil.isNotEmpty(fileResps)) {
            List<BizFileResp> cn = fileResps.stream().filter(f -> Objects.equals(f.getBizType(), FileBizTypeEnum.MAIN_INDUSTRY_CN.getBizType())).toList();
            if (CollUtil.isNotEmpty(cn)) {
                mainIndustry.setCnRelatedId(cn.get(0).getRelatedId());
            }
            List<BizFileResp> en = fileResps.stream().filter(f -> Objects.equals(f.getBizType(), FileBizTypeEnum.MAIN_INDUSTRY_EN.getBizType())).toList();
            if (CollUtil.isNotEmpty(en)) {
                mainIndustry.setEnRelatedId(en.get(0).getRelatedId());
            }
        }
        //关联关系
        categoryRelationService.insertBatch(addVo.getCategoryIds(), industryId);
        int insert = baseMapper.insert(mainIndustry);
        // 修改客户到ES
        updateCustomerToEs(Lists.newArrayList(mainIndustry.getIndustryId()));
        return BaseResult.ofSuccess(insert);
    }

    /**
     * 修改主营行业
     *
     * @param reqVo 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = MainIndustryEditDataVo.class,
            tablePreFix = TablePreFixEnum.MAIN_INDUSTRY, keyPreFix = RedisCachePreFixEnum.MAIN_INDUSTRY,
            beanClass = PdMainIndustryEditDataBuildService.class, method = "getMainIndustryEditData")
    public BaseResult<Object> updateIndustry(MainIndustryEditReqVo reqVo,
                                             MainIndustryEditDataVo mainIndustryEditDataVo) {
        MainIndustryAddVo addVo = reqVo.getMainIndustryAddVo();
        ProductMainIndustry productMainIndustry = baseMapper.selectById(addVo.getIndustryId());

        //删除原文件
        if (ObjectUtil.isEmpty(addVo.getFileId())) {
            fileRelatedService.deleteRelatedByIds(Lists.newArrayList(productMainIndustry.getCnRelatedId()),
                    addVo.getIndustryId(), FileObjTypeEnum.MAIN_INDUSTRY.getObjType());
            addVo.setFileId(null);
        }
        if (ObjectUtil.isEmpty(addVo.getEnFileId())) {
            fileRelatedService.deleteRelatedByIds(Lists.newArrayList(productMainIndustry.getEnRelatedId()),
                    addVo.getIndustryId(), FileObjTypeEnum.MAIN_INDUSTRY.getObjType());
            addVo.setEnFileId(null);
        }

        //修改行业分类信息
        List<ProductIndustryCategoryRelation> relations = categoryRelationService.getBaseMapper().selectList(
                new LambdaQueryWrapper<ProductIndustryCategoryRelation>().
                        eq(ProductIndustryCategoryRelation::getIndustryId, addVo.getIndustryId()));
        List<Long> oldCategoryIds = relations.stream().map(ProductIndustryCategoryRelation::getCategoryId)
                .toList();
        Collection<Long> disjunction = CollUtil.disjunction(oldCategoryIds, addVo.getCategoryIds());
        if (CollUtil.isNotEmpty(disjunction)) {
            //删除旧数据
            categoryRelationService.getBaseMapper().delete(new LambdaQueryWrapper<ProductIndustryCategoryRelation>().
                    eq(ProductIndustryCategoryRelation::getIndustryId, addVo.getIndustryId()));
            //新增新的关联关系
            categoryRelationService.insertBatch(addVo.getCategoryIds(), addVo.getIndustryId());
        }

        // 附件
        BizFileReq fileReq = addVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(addVo.getIndustryId());
            sysFileService.updateFileRelated(fileReq);
        }
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjIdAndObjType(addVo.getIndustryId(), FileObjTypeEnum.MAIN_INDUSTRY.getObjType());
        if (CollUtil.isNotEmpty(fileResps)) {
            List<BizFileResp> cn = fileResps.stream().filter(f -> Objects.equals(f.getBizType(), FileBizTypeEnum.MAIN_INDUSTRY_CN.getBizType())).toList();
            if (CollUtil.isNotEmpty(cn)) {
                productMainIndustry.setCnRelatedId(cn.get(0).getRelatedId());
            }
            List<BizFileResp> en = fileResps.stream().filter(f -> Objects.equals(f.getBizType(), FileBizTypeEnum.MAIN_INDUSTRY_EN.getBizType())).toList();
            if (CollUtil.isNotEmpty(en)) {
                productMainIndustry.setEnRelatedId(en.get(0).getRelatedId());
            }
        }
        BeanUtils.copyProperties(addVo, productMainIndustry);
        baseMapper.updateById(productMainIndustry);
        // 修改客户到ES
        updateCustomerToEs(Lists.newArrayList(productMainIndustry.getIndustryId()));
        return BaseResult.ofSuccess(mainIndustryEditDataVo);

    }

    /**
     * 批量删除主营行业
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> batchDeleteByIds(List<Long> idList) {

        List<ProductMainIndustry> mainIndustries = baseMapper.selectList(new LambdaQueryWrapper<ProductMainIndustry>()
                .in(ProductMainIndustry::getIndustryId, idList));
        if (mainIndustries.size() != idList.size()) {
            return BaseResult.ofFail(ProductErrorCode.SELECTED_INDUSTRY_LIST_CONTAINS_ABNORMAL_INFORMATION);
        }

        //判断该行业已经被产品档案、供应商、客户使用
        if (Boolean.FALSE.equals(industryUsedCheck(idList))) {
            return BaseResult.ofFail(ProductErrorCode.THE_MAIN_INDUSTRY_HAS_BEEN_CITED);
        }

        //删除关联关系
        categoryRelationService.getBaseMapper().delete(new LambdaQueryWrapper<ProductIndustryCategoryRelation>()
                .in(ProductIndustryCategoryRelation::getIndustryId, idList));

        //删除库里数据
        baseMapper.logicBatchDelete(idList);

        //删除关联文件
        sysFileService.deleteFileByObjIds(idList);

        // 修改客户到ES
        updateCustomerToEs(idList);
        return BaseResult.ofSuccess(idList.size());
    }

    private Boolean industryUsedCheck(List<Long> idList) {
        //产品档案引用
        Integer productUsed = baseMapper.productUsed(idList);
        //供货商引用
        Integer supplierUsed = baseMapper.supplierUsed(idList);
        //客户引用
        Integer customerUsed = baseMapper.customerUsed(idList);

        return productUsed + supplierUsed + customerUsed <= 0;
    }

    /**
     * 启用和禁用
     *
     * @return 操作是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            return BaseResult.ofFail(AdminErrorCode.THE_STATUS_YOU_SELECTED_IS_OUT_OF_RANGE);
        }
        //校验，传递的参数状态必须全部为修改状态的对立状态
        List<ProductMainIndustry> mainIndustries = baseMapper.selectList(new LambdaQueryWrapper<ProductMainIndustry>()
                .in(ProductMainIndustry::getIndustryId, reqVo.getIdList()));
        Set<Integer> enableOrDisabled = mainIndustries.stream().map(ProductMainIndustry::getEnabledDisabled)
                .collect(Collectors.toSet());

        if (enableOrDisabled.size() > 1 || enableOrDisabled.contains(reqVo.getStatus())) {
            if (EnableDisableEnum.ENABLE.getValue() == reqVo.getStatus()) {
                return BaseResult.ofFail(ProductErrorCode.OPERATED_SELECTED_INDUSTRY_LIST_CONTAINS_ENABLED_STATUS_DATA);
            } else {
                return BaseResult.ofFail(ProductErrorCode.OPERATED_SELECTED_INDUSTRY_LIST_CONTAINS_DISABLED_STATUS_DATA);
            }
        }
        return QuickSqlUtil.enableOrDisable(reqVo, baseMapper, "enabled_disabled");
    }

    /**
     * 根据id获取行业信息
     *
     * @param id 行业分类id
     * @return 行业信息详情
     */
    public BaseResult<ProductIndustryDetailRespVo> getIndustryDetailById(Long id) {
        //查询文件详情信息
        // 组织参与查询条件，其它组织的行业查不到即按无数据处理
        ProductIndustryDetailRespVo respVo = baseMapper.getIndustryDetailById(id, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNull(respVo)) {
            return BaseResult.ofFail(ProductErrorCode.NOT_EXIST);
        }
        respVo.setFileResp(fileRelatedSearchService.getFullFileByObjId(id));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 所有可用的主营行业列表
     *
     * @return 返回主营行业列表
     */
    public BaseResult<List<ProductIndustryPageRespVo>> industries() {
        return BaseResult.ofSuccess(baseMapper.industries(SecurityUtil.getUser().getOrgId()));
    }

    public BaseResult<List<ProductIndustryDownListVo>> downList(Long brandId) {
        return BaseResult.ofSuccess(baseMapper.downList(brandId, SecurityUtil.getUser().getOrgId()));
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
        List<ProductMainIndustry> manages = this.list(new LambdaQueryWrapper<ProductMainIndustry>()
                .in(ProductMainIndustry::getIndustryId, ids));
        for (ProductMainIndustry info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getIndustryCode());
            model.setObjId(info.getIndustryId());
            codes.add(model);
        }
        return codes;
    }

    public void updateCustomerToEs(List<Long> industryIds) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .in(CrmBaseIndustry::getIndustryId, industryIds);
        List<CrmBaseIndustry> crmBaseIndustries = crmBaseIndustryService.list(queryWrapper);
        if (CollUtil.isNotEmpty(crmBaseIndustries)) {
            List<Long> customerIds = crmBaseIndustries.stream().map(CrmBaseIndustry::getCustomerId).toList();
            crmCustomerEsService.buildAndSaveCustomerListToEs(customerIds);
        }
    }


    public BaseResult<List<SysBrand>> brandDownList(ProductIndustryPageVo industryPageVo) {
        if (ObjectUtil.isNotNull(industryPageVo.getCreateTimeEnd())) {
            industryPageVo.setCreateTimeEnd(DateUtil.endOfDay(industryPageVo.getCreateTimeEnd()));
        }
        return BaseResult.ofSuccess(baseMapper.brandDownList(industryPageVo));
    }

    public List<ProductMainIndustry> listMainIndustryByPdIds(List<Long> pdIds) {
        return baseMapper.listMainIndustryByPdIds(pdIds);
    }
}
