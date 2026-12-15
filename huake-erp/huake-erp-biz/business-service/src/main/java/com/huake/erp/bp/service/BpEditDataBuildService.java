package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.vo.req.BpCarrierEditDataVo;
import com.huake.erp.bp.vo.req.BpDealingEditDataVo;
import com.huake.erp.bp.vo.req.BpSupplierEditDataVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 业务伙伴
 */
@Service
@Slf4j
public class BpEditDataBuildService {
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private BpCarrierArchivesService bpCarrierArchivesService;
    @Resource
    private BpDealingsArchivesService bpDealingsArchivesService;
    @Resource
    private BpCommonService commonService;
    @Resource
    private BpCategoryService categoryService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 组装数据 反射调用，勿删
     */
    @ReflectionMethod
    public BpSupplierEditDataVo getSupplierEditData(Long id) {
        List<BpSupplierEditDataVo> editData = getSupplierEditData(CollUtil.toList(id));
        return CollUtil.isEmpty(editData) ? null : editData.get(0);
    }

    /**
     * 反射调用，勿删
     */
    public List<BpSupplierEditDataVo> getSupplierEditData(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return CollUtil.newArrayList();
        }
        List<BpSupplierEditDataVo> supplierEditDataVos = new ArrayList<>();
        List<BpSupplierArchivesBase> bases = bpSupplierArchivesService.listByIds(idList);
        List<BpSupplierArchivesDetails> details = bpSupplierArchivesService.selectDetailsBySupplierIds(idList);
        if (CollUtil.isEmpty(bases) || CollUtil.isEmpty(details)) {
            return CollUtil.newArrayList();
        }
        Map<Long, BpSupplierArchivesBase> baseMap = bases
                .stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, p -> p));
        Map<Long, BpSupplierArchivesDetails> detailMap =
                details.stream().collect(Collectors.toMap(BpSupplierArchivesDetails::getSupplierId, p -> p));
        Map<String, String> operateTypeMap = DictUtils.selectDictByType(
                DictDataEnum.SYS_OPERATE_TYPE.getDictType());
        Map<String, String> taxpayerCertificationMap = DictUtils.selectDictByType(
                DictDataEnum.SYS_TAXPAYER_CERTIFICATION_TYPE.getDictType());
        Map<String, String> paymentTermMap = DictUtils.selectDictByType(
                DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        Map<Long, BpJointNameExtRespVo> categoryNameAndChargeUserNameMap = commonService.joinedCategoryNameAndChargeUserName(idList);
        idList.forEach(id -> {
            BpSupplierArchivesBase base = baseMap.get(id);
            BpSupplierArchivesDetails detail = detailMap.get(id);
            BpSupplierEditDataVo supplierEditDataVo = new BpSupplierEditDataVo();
            BeanUtils.copyProperties(base, supplierEditDataVo);
            BeanUtils.copyProperties(detail, supplierEditDataVo);
            if (categoryNameAndChargeUserNameMap.containsKey(id)) {
                supplierEditDataVo.setChargeUserName(categoryNameAndChargeUserNameMap.get(id).getChargeUserNames());
                supplierEditDataVo.setCategoryName(categoryNameAndChargeUserNameMap
                        .get(id).getCategoryNames());
            }
            //等级
            supplierEditDataVo.setSupplierLevel(CustomerLevelEnum.getLevelByValue(
                    base.getSupplierLevel()));
            //经营类型
            supplierEditDataVo.setOperateTypeName(operateTypeMap
                    .get(String.valueOf(base.getOperateType())));
            //纳税人资质
            supplierEditDataVo.setTaxpayerCertificationName(taxpayerCertificationMap
                    .get(String.valueOf(base.getTaxpayerCertification())));
            //付款条款
            supplierEditDataVo.setPaymentTerms(paymentTermMap
                    .get(String.valueOf(detail.getPaymentClause())));

            supplierEditDataVo.setCountryPair(KeyValuePair.of(detail.getCountryId(), detail.getCountryName()));
            supplierEditDataVo.setPaymentTermsPair(KeyValuePair.of(detail.getPaymentClause(), supplierEditDataVo.getPaymentTerms()));
            supplierEditDataVo.setOperateTypePair(KeyValuePair.of(base.getOperateType(), supplierEditDataVo.getOperateTypeName()));

            supplierEditDataVos.add(supplierEditDataVo);
        });
        return supplierEditDataVos;
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public BpDealingEditDataVo getDealingsEditData(Long id) {
        log.info("buildEditData:{}", id);
        BaseResult<BpDealingsArchivesExtRespVo> byId = bpDealingsArchivesService.getById(id);
        if (!byId.isSuccess()) {
            return null;
        }
        BpDealingsArchivesExtRespVo dealingsArchives = byId.getData();
        BpDealingEditDataVo bpDealingEditDataVo = new BpDealingEditDataVo();
        BeanUtils.copyProperties(dealingsArchives, bpDealingEditDataVo);
        BeanUtils.copyProperties(dealingsArchives.getDealingsArchivesDetails(), bpDealingEditDataVo);
        // 组装数据
        bpDealingEditDataVo.setDealingsLevel(CustomerLevelEnum.getLevelByValue(
                dealingsArchives.getDealingsLevel()));
        bpDealingEditDataVo.setChargeUserName(dealingsArchives.getChargeUserList().stream().map(BpChargeUserRespVo::getChargeUserName)
                .collect(Collectors.joining(StrPool.COMMA)));
        bpDealingEditDataVo.setCategoryName(categoryService.getCategoryName(dealingsArchives.getCategoryList()));
        bpDealingEditDataVo.setCountryPair(KeyValuePair.of(dealingsArchives.getDealingsArchivesDetails().getCountryId(),
                dealingsArchives.getDealingsArchivesDetails().getCountryName()));
        bpDealingEditDataVo.setPaymentTermsPair(KeyValuePair.of(dealingsArchives.getDealingsArchivesDetails().getPaymentClause(), bpDealingEditDataVo.getPaymentTerms()));
        return bpDealingEditDataVo;
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public BpCarrierEditDataVo getCarrierEditData(Long id) {
        log.info("buildEditData:{}", id);
        BaseResult<BpCarrierArchivesExtRespVo> byId = bpCarrierArchivesService.getById(id);
        if (!byId.isSuccess()) {
            return null;
        }
        BpCarrierArchivesExtRespVo carrierArchives = byId.getData();
        BpCarrierEditDataVo bpCarrierEditDataVo = new BpCarrierEditDataVo();
        BeanUtils.copyProperties(carrierArchives, bpCarrierEditDataVo);
        BeanUtils.copyProperties(carrierArchives.getCarrierArchivesDetails(), bpCarrierEditDataVo);
        // 组装数据
        bpCarrierEditDataVo.setCarrierLevel(CustomerLevelEnum.getLevelByValue(
                carrierArchives.getCarrierLevel()));
        bpCarrierEditDataVo.setChargeUserName(carrierArchives.getChargeUserList().stream().map(BpChargeUserRespVo::getChargeUserName)
                .collect(Collectors.joining(StrPool.COMMA)));
        bpCarrierEditDataVo.setCategoryName(categoryService.getCategoryName(carrierArchives.getCategoryList()));
        bpCarrierEditDataVo.setCountryPair(KeyValuePair.of(carrierArchives.getCarrierArchivesDetails().getCountryId(),
                carrierArchives.getCarrierArchivesDetails().getCountryName()));
        bpCarrierEditDataVo.setPaymentTermsPair(KeyValuePair.of(carrierArchives.getCarrierArchivesDetails().getPaymentClause(), bpCarrierEditDataVo.getPaymentTerms()));
        return bpCarrierEditDataVo;
    }

}
