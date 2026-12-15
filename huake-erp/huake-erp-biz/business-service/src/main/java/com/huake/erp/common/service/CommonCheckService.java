package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.resp.SysFieldModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldVo;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.service.PdPriceSpuService;
import com.huake.erp.system.service.SysOrgFieldService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Slf4j
@Service
public class CommonCheckService {

    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysOrgFieldService sysOrgFieldService;
    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;
    @Resource
    private PdPriceSpuService pdPriceSpuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    /**
     * 校验部门或岗位的状态-是否被禁用
     *
     * @param type          1：按部门，2：按岗位
     * @param deptOrPostIds 部门或岗位id集合
     * @return BaseResult
     */
    public BaseResult<Boolean> checkDeptOrPostStatus(Integer type, List<Long> deptOrPostIds) {
        if (type == 1) {
            List<SysDept> depts = sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                    .in(SysDept::getDeptId, deptOrPostIds));
            for (SysDept dept : depts) {
                if (dept.getDeptStatus() == 1) {
                    return BaseResult.ofSuccess(Boolean.FALSE);
                }
            }
        }
        if (type == 2) {
            List<SysPost> posts = sysPostService.list(new LambdaQueryWrapper<SysPost>()
                    .in(SysPost::getPostId, deptOrPostIds));
            for (SysPost post : posts) {
                if (post.getPostStatus() == 1) {
                    return BaseResult.ofSuccess(Boolean.FALSE);
                }
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 产品引用校验必填项
     *
     * @param id 产品id
     * @return BaseResult
     */
    public BaseResult<Boolean> pdReferenceCheck(Long id) {

        // 获取产品基础信息
        PdInfoSpu pdInfoSpu = pdInfoSpuService.getById(id);
        if (Objects.isNull(pdInfoSpu)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }

        // 获取产品详细信息
        PdInfoDetail pdInfoDetail = pdInfoDetailService.getById(id);

        // 获取系统设置
        SysParamSetting paramSettingValue = sysParamSettingService
                .getParamSettingValue(SysParamKeyEnum.PD_IS_PRODUCT_REFERENCE_VERIFICATION.getParamKey());

        // 校验系统必填项：中文名称、英文名称、产品分类、计量单位
        if (!validateRequiredFields(pdInfoSpu, pdInfoDetail)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }

        // 校验配置勾选的必填项
        if (Boolean.TRUE.equals(Boolean.valueOf(paramSettingValue.getParamValue()))) {
            // 查询模块信息，拿到模块id
            SysRuleBill sysRuleBill = sysRuleBillService.getByCodeEnum(SysRuleBillCodeEnum.PRODUCT_ARCHIVES);
            if (Objects.isNull(sysRuleBill)) {
                log.error(">>> 产品档案单据配置不存在");
                return BaseResult.ofSuccess(Boolean.FALSE);
            }

            // 查询当前产品的系统字段配置
            List<SysFieldModuleVo> fieldModuleVos = sysOrgFieldService.list(sysRuleBill.getId());
            if (CollUtil.isEmpty(fieldModuleVos)) {
                log.error(">>> 未找到任何字段配置");
                return BaseResult.ofSuccess(Boolean.FALSE);
            }

            if (productInfoFieldCheckMethod(id, fieldModuleVos, pdInfoSpu, pdInfoDetail)) {
                return BaseResult.ofSuccess(Boolean.FALSE);
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 按模块校验产品档案的自定义必填项，排除系统自动记录的创建人。
     *
     * @param id 产品id
     * @param fieldModuleVos 产品档案字段配置
     * @param pdInfoSpu 产品基础信息
     * @param pdInfoDetail 产品详细信息
     * @return 是否存在未填写的自定义必填项
     */
    private boolean productInfoFieldCheckMethod(Long id,
                                                List<SysFieldModuleVo> fieldModuleVos,
                                                PdInfoSpu pdInfoSpu,
                                                PdInfoDetail pdInfoDetail) {
        // 缓存相关对象，避免重复查询
        // 产品指导价信息
        List<PdPriceSpu> pdPriceSpus = pdPriceSpuService.list(new LambdaQueryWrapper<PdPriceSpu>().eq(PdPriceSpu::getPdId, id));
        // 产品供货商信息
        List<PdInfoSku> pdInfoSkus = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>().eq(PdInfoSku::getPdId, id));
        // 产品包装信息
        List<PdPackage> pdPackage = pdPackageService.getByPdId(id);
        // 产品库存信息
        PdInfoInventory pdInfoInventory = pdInfoInventoryService.getInventoryByPdId(id);

        for (SysFieldModuleVo fieldModuleVo : fieldModuleVos) {
            String mdlCode = fieldModuleVo.getMdlCode();
            // 获取模块下字段集合
            List<SysFieldVo> fieldList = fieldModuleVo.getFieldList();
            if (CollUtil.isEmpty(fieldList)) {
                // 跳过空字段列表
                continue;
            }
            // 创建人由系统自动记录，不参与产品引用时的自定义必填校验。
            fieldList = fieldList.stream()
                    .filter(field -> !"createName".equals(field.getFieldCode())
                            && !"createBy".equals(field.getFieldCode()))
                    .toList();
            if (pdInfoCheck(pdInfoSpu, pdInfoDetail, mdlCode, fieldList)) {
                return true;
            }

            if (pdOtherInfoCheck(mdlCode, fieldList, pdPriceSpus, pdInfoSkus, pdInfoInventory, pdPackage)) {
                return true;
            }
        }
        return false;
    }

    private boolean pdOtherInfoCheck(String mdlCode,
                                     List<SysFieldVo> fieldList,
                                     List<PdPriceSpu> pdPriceSpus,
                                     List<PdInfoSku> pdInfoSkus,
                                     PdInfoInventory pdInfoInventory,
                                     List<PdPackage> pdPackage) {
        // 指导价信息
        if ("price".equals(mdlCode) && priceFieldCheck(fieldList, pdPriceSpus)) {
            return true;
        }

        // 供货商信息
        if ("supplier".equals(mdlCode) && supplierFieldCheck(fieldList, pdInfoSkus)) {
            return true;
        }

        // 库存信息
        if ("inventory".equals(mdlCode) && inventoryFieldCheck(fieldList, pdInfoInventory)) {
            return true;
        }

        // 包裹信息
        return "pack".equals(mdlCode) && packFieldCheck(fieldList, pdPackage);
    }

    private boolean pdInfoCheck(PdInfoSpu pdInfoSpu, PdInfoDetail pdInfoDetail, String mdlCode, List<SysFieldVo> fieldList) {
        // 基本信息
        if ("base".equals(mdlCode) && baseFieldCheck(fieldList, pdInfoSpu)) {
            return true;
        }

        // 详细信息
        return "detail".equals(mdlCode) && detailFieldCheck(fieldList, pdInfoDetail);
    }

    private boolean packFieldCheck(List<SysFieldVo> fieldList, List<PdPackage> pdPackage) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                if (Objects.isNull(pdPackage)) {
                    log.error(">>> 产品包装信息不存在");
                    return true;
                }
                for (PdPackage aPackage : pdPackage) {
                    Object fieldValue = getPdPackageFieldValue(aPackage, i.getFieldCode());
                    if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                        return true;
                    }
                }

            }
        }
        return false;
    }

    private boolean inventoryFieldCheck(List<SysFieldVo> fieldList, PdInfoInventory pdInfoInventory) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                if (Objects.isNull(pdInfoInventory)) {
                    log.error(">>> 产品库存信息不存在");
                    return true;
                }
                Object fieldValue = getPdInfoInventoryFieldValue(pdInfoInventory, i.getFieldCode());
                if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean supplierFieldCheck(List<SysFieldVo> fieldList, List<PdInfoSku> pdInfoSkus) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                if (CollUtil.isEmpty(pdInfoSkus)) {
                    log.error(">>> 产品供货商信息不存在");
                    return true;
                }
                for (PdInfoSku pdInfoSku : pdInfoSkus) {
                    Object fieldValue = getPdInfoSkuFieldValue(pdInfoSku, i.getFieldCode());
                    if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean priceFieldCheck(List<SysFieldVo> fieldList, List<PdPriceSpu> pdPriceSpus) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                if (CollUtil.isEmpty(pdPriceSpus)) {
                    log.error(">>> 产品指导价信息不存在");
                    return true;
                }
                for (PdPriceSpu pdPriceSpu : pdPriceSpus) {
                    Object fieldValue = getPdPriceFieldValue(pdPriceSpu, i.getFieldCode());
                    if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean detailFieldCheck(List<SysFieldVo> fieldList, PdInfoDetail pdInfoDetail) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                Object fieldValue = getPdInfoDetailFieldValue(pdInfoDetail, i.getFieldCode());
                if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean baseFieldCheck(List<SysFieldVo> fieldList, PdInfoSpu pdInfoSpu) {
        for (SysFieldVo i : fieldList) {
            if (Boolean.TRUE.equals(i.getIsRequired())) {
                Object fieldValue = getPdInfoSpuFieldValue(pdInfoSpu, i.getFieldCode());
                if (Objects.isNull(fieldValue) || CharSequenceUtil.isBlank(String.valueOf(fieldValue))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 校验系统必填项：中文名称、英文名称、产品分类、计量单位
     */
    private boolean validateRequiredFields(PdInfoSpu pdInfoSpu, PdInfoDetail pdInfoDetail) {
        if (CharSequenceUtil.isBlank(pdInfoSpu.getPdCnName())) {
            return false;
        }
        if (CharSequenceUtil.isBlank(pdInfoSpu.getPdEnName())) {
            return false;
        }
        if (Objects.isNull(pdInfoDetail) || CharSequenceUtil.isBlank(pdInfoDetail.getMeterUnitName())) {
            return false;
        }
        return !CollUtil.isEmpty(pdBaseCategoryService.getCategoryByProductId(pdInfoSpu.getPdId()));
    }

    /**
     * 获取产品包装信息中的字段值
     */
    private Object getPdPackageFieldValue(PdPackage pdPackage, String fieldName) {
        try {
            Field field = PdPackage.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdPackage);
        } catch (Exception e) {
            log.error(">>> 产品引用校验包裹必填项时通过反射获取字段值失败，pdId:{}", pdPackage.getPdId(), e);
            return null;
        }
    }

    /**
     * 获取产品库存信息中的字段值
     */
    private Object getPdInfoInventoryFieldValue(PdInfoInventory pdInfoInventory, String fieldName) {
        try {
            Field field = PdInfoInventory.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdInfoInventory);
        } catch (Exception e) {
            log.error(">>> 产品引用校验库存必填项时通过反射获取字段值失败，pdId:{}", pdInfoInventory.getPdId(), e);
            return null;
        }
    }

    /**
     * 获取产品供货商信息中的字段值
     */
    private Object getPdInfoSkuFieldValue(PdInfoSku pdInfoSku, String fieldName) {
        try {
            Field field = PdInfoSku.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdInfoSku);
        } catch (Exception e) {
            log.error(">>> 产品引用校验供货商必填项时通过反射获取字段值失败，pdId:{}", pdInfoSku.getPdId(), e);
            return null;
        }
    }

    /**
     * 获取产品指导价信息中的字段值
     */
    private Object getPdPriceFieldValue(PdPriceSpu pdPriceSpu, String fieldName) {
        try {
            Field field = PdPriceSpu.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdPriceSpu);
        } catch (Exception e) {
            log.error(">>> 产品引用校验指导价必填项时通过反射获取字段值失败，pdId:{}", pdPriceSpu.getPdId(), e);
            return null;
        }
    }

    /**
     * 获取产品详细信息中的字段值
     */
    private Object getPdInfoDetailFieldValue(PdInfoDetail pdInfoDetail, String fieldName) {
        try {
            Field field = PdInfoDetail.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdInfoDetail);
        } catch (Exception e) {
            log.error(">>> 产品引用校验详情必填项时通过反射获取字段值失败，pdId:{}", pdInfoDetail.getPdId(), e);
            return null;
        }
    }

    /**
     * 获取产品基本信息中的字段值
     */
    private Object getPdInfoSpuFieldValue(PdInfoSpu pdInfoSpu, String fieldName) {
        try {
            Field field = PdInfoSpu.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(pdInfoSpu);
        } catch (Exception e) {
            log.error(">>> 产品引用校验基本信息必填项时通过反射获取字段值失败，pdId:{}", pdInfoSpu.getPdId(), e);
            return null;
        }
    }

    public BaseResult<Boolean> getPdReferenceSetting() {
        // 获取系统设置
        SysParamSetting paramSettingValue = sysParamSettingService
                .getParamSettingValue(SysParamKeyEnum.PD_IS_PRODUCT_REFERENCE_VERIFICATION.getParamKey());
        return BaseResult.ofSuccess(Boolean.parseBoolean(paramSettingValue.getParamValue()));
    }

    public BaseResult<List<Long>> pdReferenceCheckIds(List<Long> ids) {
        List<Long> validIds = new ArrayList<>();

        if (ids != null) {
            for (Long id : ids) {
                if (id != null && pdReferenceCheckSimple(id).getData()) {
                    validIds.add(id);
                }
            }
        }

        return BaseResult.ofSuccess(validIds);
    }

    /**
     * 产品引用校验必填项
     *
     * @param id 产品id
     * @return BaseResult
     */
    public BaseResult<Boolean> pdReferenceCheckSimple(Long id) {
        // 获取产品基础信息
        PdInfoSpu pdInfoSpu = pdInfoSpuService.getById(id);
        if (Objects.isNull(pdInfoSpu)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        // 获取产品详细信息
        PdInfoDetail pdInfoDetail = pdInfoDetailService.getById(id);
        // 校验系统必填项：中文名称、英文名称、产品分类、计量单位
        if (!validateRequiredFields(pdInfoSpu, pdInfoDetail)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }
}
