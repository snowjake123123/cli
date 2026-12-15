package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.EditDataCachePrefix;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmOpenPoolDeptRelationMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.DictUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 客户缓存数据处理
 *
 * @author heyangyang
 * @since 2023-07-21
 */
@Service
public class CrmCustomerCacheService {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmChargeUserService chargeUserService;
    @Resource
    private CrmOpenPoolDeptRelationMapper openPoolDeptRelationMapper;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysUserQueryService userQueryService;

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public EditBase getEditData(Long customerId) {
        List<? extends EditBase> editData = getEditData(CollUtil.toList(customerId));
        if (CollUtil.isEmpty(editData)) {
            return null;
        }
        return editData.get(0);
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public List<? extends EditBase> getEditData(List<Long> customerIds) {
        return dataHandler(customerIds);
    }

    /**
     * 构建缓存
     *
     * @param customerListVos 客户集合数据
     * @return 客户多个缓存数据
     */
    public List<? extends EditBase> buildList(List<CrmCustomerListVo> customerListVos) {
        if (CollUtil.isEmpty(customerListVos)) {
            return CollUtil.newArrayList();
        }
        List<Long> idList = customerListVos.stream().map(CrmCustomerListVo::getCustomerId).toList();
        return dataHandler(idList);
    }

    private List<? extends EditBase> dataHandler(List<Long> idList) {
        List<CrmEditDataVo> editDataVos = new ArrayList<>();
        List<CrmCustomerBase> bases = crmCustomerBaseService.getBaseMapper().selectByIds(idList);
        List<CrmCustomerDetail> details = crmCustomerDetailService.getBaseMapper().getCustomerDetailByCustomerIds(idList);
        if (CollUtil.isEmpty(bases) || CollUtil.isEmpty(details)) {
            return CollUtil.newArrayList();
        }
        Map<Long, CrmCustomerBase> baseMap = bases.stream().collect(
                Collectors.toMap(CrmCustomerBase::getCustomerId, p -> p));
        Map<Long, CrmCustomerDetail> detailMap = details.stream().collect(
                Collectors.toMap(CrmCustomerDetail::getCustomerId, p -> p));
        Map<String, String> dealStatusMap = DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        // 分管人
        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap = chargeUserService
                .getCrmChargeUserByCustomIds(idList)
                .stream()
                .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        // 所属部门
        Set<Long> openSeaCustomerIds = bases.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerBase::getCustomerId)
                .collect(Collectors.toSet());
        Map<Long, List<CrmOpenPoolDeptRelation>> deptRelateMap = new HashMap<>();
        List<SysDept> deptList = new ArrayList<>();
        if (CollUtil.isNotEmpty(openSeaCustomerIds)) {
            List<CrmOpenPoolDeptRelation> deptRelations = openPoolDeptRelationMapper.selectList(new LambdaQueryWrapper<CrmOpenPoolDeptRelation>()
                    .in(CrmOpenPoolDeptRelation::getCustomerId, openSeaCustomerIds));
            if (CollUtil.isNotEmpty(deptRelations)) {
                List<Long> deptIds = deptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).distinct().toList();
                deptList = deptService.listByIds(deptIds);
                deptRelateMap = deptRelations.stream()
                        .collect(Collectors.groupingBy(CrmOpenPoolDeptRelation::getCustomerId));
            }
        }
        Map<String, String> collectionTermsMap = DictUtils.selectDictByType(DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        Map<String, Object> certificatesTypeMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.ID_TYPE);
        Map<Long, List<CrmOpenPoolDeptRelation>> finalDeptRelateMap = deptRelateMap;
        List<SysDept> finalDeptList = deptList;
        idList.forEach(id -> {
            CrmCustomerBase base = baseMap.get(id);
            CrmCustomerDetail detail = detailMap.get(id);
            CrmEditDataVo crmEditDataVo = new CrmEditDataVo();
            BeanUtil.copyProperties(base, crmEditDataVo);
            BeanUtil.copyProperties(detail, crmEditDataVo);
            if (Objects.nonNull(detail.getCreditLine()) && BigDecimal.ZERO.compareTo(detail.getCreditLine()) == 0) {
                crmEditDataVo.setCreditLine("0");
            }
            // 组装数据
            //成交状态
            crmEditDataVo.setDealStatus(dealStatusMap.getOrDefault(crmEditDataVo.getDealStatus(), "未完成"));
            //客户等级
            crmEditDataVo.setCustomerLevelName(CustomerLevelEnum.getLevelByValue(base.getCustomerLevel()));
            //分管人
            crmEditDataVo.setChargeUserName(StringUtils.EMPTY);
            if (CollUtil.isNotEmpty(crmChargeUserCustomIdMap) && crmChargeUserCustomIdMap.containsKey(id)) {
                Stream<CrmChargeUserVo> userVoStream = crmChargeUserCustomIdMap.get(id)
                        .stream().sorted(Comparator.comparing(CrmChargeUserVo::getUserId));
                crmEditDataVo.setChargeUserName(
                        userVoStream.map(CrmChargeUserVo::getRealName)
                                .collect(Collectors.joining(StrPool.COMMA)));
            }
            //收款条件
            crmEditDataVo.setCollectionTerms(collectionTermsMap.getOrDefault(detail.getCollectionTerms(), ""));
            //证件类型
            crmEditDataVo.setCertificatesType(String.valueOf(certificatesTypeMap.getOrDefault(String.valueOf(detail.getCertificatesType()), "")));
            // 成立日期
            crmEditDataVo.setEstablishDate(DateUtil.formatDate(detail.getEstablishDate()));
            // 公海部门
            if (Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), base.getCustomerStatus())) {
                List<CrmOpenPoolDeptRelation> deptRelations = finalDeptRelateMap.getOrDefault(id, Lists.newArrayList());
                if (CollUtil.isNotEmpty(deptRelations)) {
                    List<Long> deptIds = deptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).toList();
                    crmEditDataVo.setDeptName(finalDeptList.stream().filter(dept -> deptIds.contains(dept.getDeptId()))
                            .map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA)));
                }
            }
            crmEditDataVo.setCountryPair(KeyValuePair.of(detail.getCountryId(),
                    detail.getCountryName()));
            crmEditDataVo.setCollectionTermsPair(KeyValuePair.of(detail.getCollectionTerms(), crmEditDataVo.getCollectionTerms()));
            crmEditDataVo.setCustomerTypePair(KeyValuePair.of(base.getCustomerType(), crmEditDataVo.getCustomerTypeName()));
            crmEditDataVo.setCertificatesTypePair(KeyValuePair.of(detail.getCertificatesType(), crmEditDataVo.getCertificatesType()));
            crmEditDataVo.setBusinessTypePair(KeyValuePair.of(base.getBusinessType(), crmEditDataVo.getBusinessTypeName()));
            crmEditDataVo.setTraceStatusPair(KeyValuePair.of(base.getTraceStatus(), crmEditDataVo.getTraceStatusName()));
            crmEditDataVo.setDealStatusPair(KeyValuePair.of(base.getDealStatus(), crmEditDataVo.getDealStatus()));
            editDataVos.add(crmEditDataVo);
        });
        return editDataVos;
    }


    /**
     * 删除缓存数据
     *
     * @param customerIds 客户id集合
     */
    public void cacheDeleteCustomerByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        // 删除缓存数据
        for (Long customerId : customerIds) {
            String key = EditDataCachePrefix.getKey(RedisCachePreFixEnum.CRM,
                    SecurityUtil.getUser().getTenantId(), SecurityUtil.getUser().getOrgId(),
                    customerId);
            RedisUtil.delete(key);
        }
    }


}
