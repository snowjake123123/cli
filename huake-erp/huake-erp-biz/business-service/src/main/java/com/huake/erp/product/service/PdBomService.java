package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.product.dao.PdBomMapper;
import com.huake.erp.product.entity.PdBom;
import com.huake.erp.product.entity.PdBomAuxiliary;
import com.huake.erp.product.entity.PdBomCategory;
import com.huake.erp.product.vo.req.PdBomPageReqVo;
import com.huake.erp.product.vo.req.PdBomProductPageReqVo;
import com.huake.erp.product.vo.req.PdBomReqVo;
import com.huake.erp.product.vo.req.PdBomUpdateBatchVo;
import com.huake.erp.product.vo.resp.PdBomAuxiliaryDetailRespVo;
import com.huake.erp.product.vo.resp.PdBomCategoryRelationRespVo;
import com.huake.erp.product.vo.resp.PdBomDetailRespVo;
import com.huake.erp.product.vo.resp.PdBomInfoRespVo;
import com.huake.erp.product.vo.resp.PdBomPageVo;
import com.huake.erp.product.vo.resp.PdBomProductDetailRespVo;
import com.huake.erp.product.vo.resp.PdBomProductPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleMenuService;
import com.huake.erp.user.service.SysUserCommonService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * bom基本信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Service
public class PdBomService extends ServiceImpl<PdBomMapper, PdBom> {

    @Resource
    private PdBomProductService pdBomProductService;
    @Resource
    private PdBomCategoryRelationService pdBomCategoryRelationService;
    @Resource
    private PdBomAuxiliaryService pdBomAuxiliaryService;
    @Resource
    private PdBomOperationRecordService pdBomOperationRecordService;
    @Resource
    private PdBomCategoryService pdBomCategoryService;
    @Resource
    private SysUserCommonService sysUserCommonService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;

    /**
     * 分页查询BOM清单
     *
     * @param reqVo 分页参数
     * @return 结果
     */
    public BaseResult<Page<PdBomPageVo>> page(@RequestBody PdBomPageReqVo reqVo) {
        setParam(reqVo);
        Page<PdBomPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PdBomPageVo> result = baseMapper.page(page, reqVo);
        // 设置BOM产品信息
        pdBomProductService.setPageResult(result.getRecords());

        // 设置BOM物料信息
        pdBomAuxiliaryService.setPageResult(result.getRecords());

        // 设置BOM分类信息
        setCategoryName(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据产品信息获取BOM分页信息
     *
     * @param reqVo 查询条件
     * @return 结果
     */
    public BaseResult<Page<PdBomProductPageVo>> productPage(PdBomProductPageReqVo reqVo) {
        setProductCreatorParam(reqVo);
        Page<PdBomProductPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PdBomProductPageVo> result = baseMapper.productPage(page, reqVo);

        List<PdBomProductPageVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 设置产品主图
            List<Long> pdIdList = records.stream().map(PdBomProductPageVo::getPdId).distinct().toList();
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIdList);
            for (PdBomProductPageVo r : records) {
                r.setMainImg(pdImgAlbumRelationMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
            }
            // 设置创建人信息
            sysUserCommonService.setUserName(records, PdBomProductPageVo::getCreateBy, PdBomProductPageVo::setCreateName);
        }

        return BaseResult.ofSuccess(result);
    }


    /**
     * 新增BOM清单
     *
     * @param bomReqVo 新增BOM清单参数
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(PdBomReqVo bomReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 校验是否有误
        ErrorCodeModel errorCodeModel = checkBomReqVo(bomReqVo, user);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        PdBom bom = bomReqVo.getBom();
        bom.setBomId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.BOM,
                BizSourceBillTypeEnum.BOM,
                bom.getBomId(), bom.getBomCode(), user.getOrgId(), user.getTenantId());
        bom.setBomCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        bom.setOrgId(SecurityUtil.getUser().getOrgId());
        bom.setCreateBy(user.getUserId());
        bom.setUpdateBy(user.getUserId());
        bom.setCreateTime(new Date());
        bom.setUpdateTime(new Date());
        save(bom);

        // 新增产品信息
        pdBomProductService.insert(bom.getBomId(), bomReqVo.getProduct(), user);

        // 新增BOM清单信息
        pdBomAuxiliaryService.insertBatch(bom.getBomId(), bomReqVo.getAuxiliaryList(), user);

        // 新增BOM分类信息
        pdBomCategoryRelationService.insertBatch(bom.getBomId(), bomReqVo.getCategoryIdList(), user);

        // 新增操作记录
        pdBomOperationRecordService.insert(bom.getBomId(), user);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询BOM清单
     *
     * @param bomId BOM清单ID
     * @return 详情结果
     */
    public BaseResult<PdBomInfoRespVo> detail(Long bomId) {
        PdBom bom = getById(bomId);
        // 档案属于其它组织时按无数据处理，避免用其它组织的单号查看档案
        if (Objects.isNull(bom)
                || !Objects.equals(bom.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(ProductErrorCode.BOM_NOT_EXIST);
        }
        // BOM详情信息
        PdBomInfoRespVo bomInfoRespVo = new PdBomInfoRespVo();
        PdBomDetailRespVo pdBomDetailRespVo = new PdBomDetailRespVo();
        BeanUtil.copyProperties(bom, pdBomDetailRespVo);
        sysUserCommonService.setUserName(Collections.singletonList(pdBomDetailRespVo), PdBom::getCreateBy, PdBomDetailRespVo::setCreateName);
        bomInfoRespVo.setBom(pdBomDetailRespVo);

        // BOM产品信息
        PdBomProductDetailRespVo product = pdBomProductService.detailByBomId(bomId);
        bomInfoRespVo.setProduct(product);

        // BOM物料信息
        List<PdBomAuxiliaryDetailRespVo> auxiliaryList = pdBomAuxiliaryService.listAuxiliaryDetailByBomId(bomId);
        bomInfoRespVo.setAuxiliaryList(auxiliaryList);

        // BOM分类信息
        bomInfoRespVo.setCategoryRelationList(pdBomCategoryRelationService.selectCategoryName(Collections.singletonList(bomId)));
        return BaseResult.ofSuccess(bomInfoRespVo);
    }

    /**
     * 修改BOM清单
     *
     * @param bomReqVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(PdBomReqVo bomReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        ErrorCodeModel errorCodeModel = checkBomReqVo(bomReqVo, user);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        PdBom bom = bomReqVo.getBom();
        bom.setCreateBy(null);
        bom.setCreateTime(null);
        bom.setUpdateBy(user.getUserId());
        bom.setUpdateTime(new Date());
        updateById(bom);

        // 更新信息
        pdBomProductService.edit(bom.getBomId(), bomReqVo.getProduct(), user);

        // 更新BOM物料信息
        pdBomAuxiliaryService.editBatch(bom.getBomId(), bomReqVo.getAuxiliaryList(), user);

        // 更新BOM分类信息
        pdBomCategoryRelationService.editBatch(bom.getBomId(), bomReqVo.getCategoryIdList(), user);

        // 修改
        pdBomOperationRecordService.edit(Collections.singletonList(bom.getBomId()), user);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除BOM清单
     *
     * @param bomIdList 删除参数
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> del(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return BaseResult.ofSuccess();
        }

        ErrorCodeModel errorCodeModel = checkBomQuoteData(bomIdList);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        removeBatchByIds(bomIdList);

        // 删除BOM清单信息
        pdBomOperationRecordService.del(bomIdList, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 启用或禁用BOM清单
     *
     * @param reqVo 启用或禁用参数
     * @return 启用或禁用结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (Objects.isNull(reqVo) || CollUtil.isEmpty(reqVo.getIdList()) || Objects.isNull(reqVo.getStatus())) {
            return BaseResult.ofSuccess();
        }
        QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper, ColumnUtil.getFieldNameToUnderlineCase(PdBom::getBomStatus));

        // 修改操作记录
        pdBomOperationRecordService.edit(reqVo.getIdList(), SecurityUtil.getUser().getOriginalUser());
        return BaseResult.ofSuccess();
    }

    /**
     * 批量修改BOM清单
     *
     * @param batchVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatch(PdBomUpdateBatchVo batchVo) {
        if (Objects.isNull(batchVo) ||
                (CollUtil.isEmpty(batchVo.getCategoryIdList()) && Objects.isNull(batchVo.getBomGrade()) && Objects.isNull(batchVo.getBomStatus()))) {
            return BaseResult.ofSuccess();
        }

        List<Long> bomIdList = Lists.newArrayList();
        if (batchVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(batchVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            List<PdBom> bomList = listByIds(batchVo.getOrderIds());
            bomIdList.addAll(bomList.stream().map(PdBom::getBomId).toList());
        } else {
            PdBomPageReqVo reqVo = batchVo.getReqVo();
            setParam(reqVo);
            Page<PdBomPageVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PdBomPageVo> result = baseMapper.page(page, reqVo);
            bomIdList.addAll(result.getRecords().stream().map(PdBomPageVo::getBomId).toList());
        }

        // 校验是否可以修改bom数据
        ErrorCodeModel errorCodeModel = checkBomQuoteData(bomIdList);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 无数据时
        if (CollUtil.isEmpty(bomIdList)) {
            return BaseResult.ofSuccess();
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();

        // 批量修改BOM分级
        if (Objects.nonNull(batchVo.getBomGrade())) {
            LambdaUpdateWrapper<PdBom> updateWrapper = new LambdaUpdateWrapper<PdBom>()
                    .set(PdBom::getBomGrade, batchVo.getBomGrade())
                    .eq(PdBom::getUpdateBy, user.getUserId())
                    .set(PdBom::getUpdateTime, new Date())
                    .in(PdBom::getBomId, bomIdList);
            update(updateWrapper);
        }

        // 批量修改状态
        if (Objects.nonNull(batchVo.getBomStatus())) {
            EnableOrDisableReqVo reqVo = new EnableOrDisableReqVo();
            reqVo.setIdList(bomIdList);
            reqVo.setStatus(batchVo.getBomStatus());
            enableOrDisable(reqVo);
        }

        // 批量修改BOM分类
        pdBomCategoryRelationService.editBatchAll(bomIdList, batchVo.getCategoryIdList(), user);

        // 修改操作记录
        pdBomOperationRecordService.edit(bomIdList, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 漏斗获取创建人信息
     *
     * @param reqVo 查询条件
     * @return 漏斗数据
     */
    public BaseResult<List<SysUser>> funnelCreator(PdBomPageReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.funnerCreator(reqVo));
    }

    public BaseResult<List<SysUser>> funnelProductCreator(PdBomProductPageReqVo reqVo) {
        setProductCreatorParam(reqVo);
        List<SysUser> sysUsers = baseMapper.funnelProductCreator(reqVo);
        List<SysUser> result = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity(), (k1, k2) -> k1)).values().stream().toList();
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取启用的BOM编码信息
     *
     * @param skuPdId 产品id
     * @return 启用的BOM编码信息
     */
    public BaseResult<List<PdBom>> getEnableBomCodeBySkuPdId(Long skuPdId) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<PdBom> bomList = Lists.newArrayList();
        // 当前租户存在BOM菜单 则查询当前租户的BOM菜单
        if (sysRoleMenuService.existsBomMenu()) {
            bomList = baseMapper.listEnableBySkuPdId(skuPdId, user.getOrgId());
        }
        return BaseResult.ofSuccess(bomList);
    }

    /**
     * 校验新增BOM清单参数
     *
     * @param bomReqVo 添加参数
     * @param user
     * @return 错误信息
     */
    private ErrorCodeModel checkBomReqVo(PdBomReqVo bomReqVo, SecurityUserInfo user) {
        // 校验是否存在 反向的数据  物料中的产品 位其他物料的主产品 本产品未其他BOM清单的物料 一起的数据
        Long bomId = bomReqVo.getBom().getBomId();
        // 获取产品信息
        Long pdId = bomReqVo.getProduct().getPdId();
        // 回去BOM清单物料产品信息
        List<Long> pdIdList = bomReqVo.getAuxiliaryList().stream().map(PdBomAuxiliary::getPdId).distinct().filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(pdIdList)) {
            if (pdIdList.contains(pdId)) {
                return ProductErrorCode.BOM_SAME_PRODUCT_ERROR;
            }

            Integer count = baseMapper.countOtherBomInfo(bomId, pdId, pdIdList, user.getOrgId());
            if (count > NumberConstants.INTEGER_ZERO) {
                return ProductErrorCode.BOM_SUPERIORS_SUBORDINATES_ERROR;
            }
        }

        // 校验分类是否存在
        if (CollUtil.isNotEmpty(bomReqVo.getCategoryIdList())) {
            List<PdBomCategory> categoryList = pdBomCategoryService.listByIds(bomReqVo.getCategoryIdList());
            if (categoryList.size() != bomReqVo.getCategoryIdList().size()) {
                return ProductErrorCode.BOM_CATEGORY_NOT_EXISTS;
            }
        }

        // 校验bom是否被引用
        if (Objects.nonNull(bomId)) {
            ErrorCodeModel errorCodeModel = checkBomQuoteData(Lists.newArrayList(bomId));
            if (Objects.nonNull(errorCodeModel)) {
                return errorCodeModel;
            }
        }
        return null;
    }

    /**
     * 查询bom被引用的数量
     *
     * @param bomIdList bomId 集合
     * @return 错误信息
     */
    private ErrorCodeModel checkBomQuoteData(List<Long> bomIdList) {
        Integer count = bizProductionOrderBaseService.countByBomId(bomIdList);
        if (count > NumberConstants.INTEGER_ZERO) {
            return ProductErrorCode.BOM_QUOTE_ERROR;
        }
        return null;
    }

    /**
     * 设置BOM分类信息
     *
     * @param records 查询结果
     */
    private void setCategoryName(List<PdBomPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> bomIdList = records.stream().map(PdBomPageVo::getBomId).toList();
        List<PdBomCategoryRelationRespVo> categoryNameList = pdBomCategoryRelationService.selectCategoryName(bomIdList);
        if (CollUtil.isEmpty(categoryNameList)) {
            return;
        }

        Map<Long, List<PdBomCategoryRelationRespVo>> bomIdMap = categoryNameList.stream()
                .collect(Collectors.groupingBy(PdBomCategoryRelationRespVo::getBomId));
        records.forEach(r -> {
            List<PdBomCategoryRelationRespVo> categoryNames = bomIdMap.get(r.getBomId());
            String categoryName = StringUtils.EMPTY;
            if (CollUtil.isNotEmpty(categoryNames)) {
                categoryName = categoryNames.stream().map(PdBomCategoryRelationRespVo::getCategoryName)
                        .collect(Collectors.joining(StrPool.COMMA));
            }
            r.setCategoryName(categoryName);
        });
    }

    /**
     * 参数调整
     *
     * @param page 查询条件
     */
    private void setParam(PdBomPageReqVo page) {
        page.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(page.getEndDate())) {
            page.setEndDate(DateUtil.endOfDay(page.getEndDate()));
        }

        if (Objects.nonNull(page.getCategoryId())) {
            // 获取所有的子分类
            page.setCategoryIdList(pdBomCategoryService.getAllChildCategoryId(page.getCategoryId()));
        }
    }

    /**
     * 产品漏斗参数设置
     *
     * @param reqVo 查询条件
     */
    private void setProductCreatorParam(PdBomProductPageReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }
}
