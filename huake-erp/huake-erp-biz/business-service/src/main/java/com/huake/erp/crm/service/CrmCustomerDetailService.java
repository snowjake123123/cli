package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.crm.dao.CrmCustomerDetailMapper;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.service.ProductMainIndustryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 客户详细信息服务
 *
 * @author heyangyang
 * @since 2022-11-30
 */

@Slf4j
@Service
public class CrmCustomerDetailService extends ServiceImpl<CrmCustomerDetailMapper, CrmCustomerDetail> {

    @Resource
    private CrmBaseIndustryService crmBaseIndustryService;
    @Resource
    private ProductMainIndustryService productMainIndustryService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private CrmCustomerWebsiteCleanService crmCustomerWebsiteCleanService;

    /**
     * 根据客户id和客户详情id获取客户数量
     *
     * @param customerId 客户id
     * @return 客户详情数量
     */
    public Long countBasicInfo(Long customerId) {
        CrmCustomerDetailSelVo crmCustomerDetailSelVo = new CrmCustomerDetailSelVo();
        crmCustomerDetailSelVo.setCustomerId(customerId);
        List<CrmCustomerDetail> crmCustomerDetails = baseMapper.selectByCrmCustomerDetailDTO(crmCustomerDetailSelVo);
        if (CollUtil.isNotEmpty(crmCustomerDetails) && crmCustomerDetails.size() == 1) {
            return crmCustomerDetails.get(0).getDetailId();
        }
        return null;
    }

    /**
     * 新增客户明细
     *
     * @param crmCustomerDetailReqVo 客户明细信息
     * @return 返回新增的个数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer insert(CrmCustomerDetailReqVo crmCustomerDetailReqVo, SecurityUserInfo user) {
        CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
        BeanUtil.copyProperties(crmCustomerDetailReqVo, crmCustomerDetail);
        int result = baseMapper.insert(crmCustomerDetail);
        crmCustomerWebsiteCleanService.replaceByCustomerIds(Collections.singletonList(crmCustomerDetailReqVo.getCustomerId()));
        // 主营行业新增
        crmBaseIndustryService.insert(crmCustomerDetailReqVo.getCustomerId(), crmCustomerDetailReqVo.getIndustryIds(), user);
        return result;
    }

    /**
     * 更新客户详细信息
     *
     * @param crmCustomerDetailReqVo 客户详细信息
     * @return 更新的客户详细信息的数量
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer update(CrmCustomerDetailReqVo crmCustomerDetailReqVo, SecurityUserInfo user) {
        CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
        BeanUtil.copyProperties(crmCustomerDetailReqVo, crmCustomerDetail);
        crmCustomerDetail.setUpdateBy(user.getUserId());
        // 更新主营行业信息
        crmBaseIndustryService.edit(crmCustomerDetailReqVo.getCustomerId(), crmCustomerDetailReqVo.getIndustryIds(), user);
        int result = baseMapper.updateByPrimaryKeySelective(crmCustomerDetail);
        crmCustomerWebsiteCleanService.replaceByCustomerIds(Collections.singletonList(crmCustomerDetailReqVo.getCustomerId()));
        return result;
    }

    /**
     * 根据客户id集合 获取客户明细信息
     *
     * @param customerIds 客户id集合
     * @return 客户明细集合
     */
    public List<CrmCustomerDetailRespVo> getDetailVoByCustomerIds(List<Long> customerIds) {
        List<CrmCustomerDetail> crmCustomerDetails = getCustomerDetailByCustomerIds(customerIds);
        ArrayList<CrmCustomerDetailRespVo> result = Lists.newArrayList();
        if (CollUtil.isNotEmpty(crmCustomerDetails) && crmCustomerDetails.size() == 2) {
            // 获取港口信息
            Map<String, Object> baseDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.PORT);
            List<CrmBaseIndustry> industryIdByCustomer = crmBaseIndustryService.getIndustryIdByCustomerIds(customerIds);
            Map<Long, List<CrmBaseIndustry>> customerIdMap =
                    industryIdByCustomer.stream().collect(Collectors.groupingBy(CrmBaseIndustry::getCustomerId));
            for (CrmCustomerDetail crmCustomerDetail : crmCustomerDetails) {
                CrmCustomerDetailRespVo crmCustomerDetailRespVo =
                        new CrmCustomerDetailRespVo();
                BeanUtil.copyProperties(crmCustomerDetail, crmCustomerDetailRespVo);
                crmCustomerDetailRespVo.setIndustryIds(Lists.newArrayList());
                List<CrmBaseIndustry> crmBaseIndustries = customerIdMap.get(crmCustomerDetail.getCustomerId());
                if (CollUtil.isNotEmpty(crmBaseIndustries)) {
                    List<Long> industryIds =
                            crmBaseIndustries.stream().map(CrmBaseIndustry::getIndustryId).toList();
                    crmCustomerDetailRespVo.setIndustryIds(industryIds);
                }
                if (Objects.nonNull(crmCustomerDetailRespVo.getHarbours()) && baseDataMap.containsKey(String.valueOf(crmCustomerDetailRespVo.getHarbours()))) {
                    crmCustomerDetailRespVo.setHarboursName((String) baseDataMap.get(String.valueOf(crmCustomerDetailRespVo.getHarbours())));
                }
                result.add(crmCustomerDetailRespVo);
            }
        }
        return result;
    }

    /**
     * 根据客户id查询客户明细信息
     *
     * @param customerId 客户id
     * @return 客户明细信息
     */
    public CrmCustomerDetailRespVo getCustomerDetailByCustomerId(Long customerId) {
        CrmCustomerDetailSelVo crmCustomerDetail = new CrmCustomerDetailSelVo();
        crmCustomerDetail.setCustomerId(customerId);
        List<CrmCustomerDetail> crmCustomerDetails = baseMapper.selectByCrmCustomerDetailDTO(crmCustomerDetail);
        if (CollUtil.isNotEmpty(crmCustomerDetails) && crmCustomerDetails.size() == 1) {
            CrmCustomerDetailRespVo crmCustomerDetailRespVo = new CrmCustomerDetailRespVo();
            BeanUtil.copyProperties(crmCustomerDetails.get(0), crmCustomerDetailRespVo);
            List<CrmBaseIndustry> industryList =
                    crmBaseIndustryService.getIndustryIdByCustomerIds(Collections.singletonList(customerId));
            List<Long> industryIds = industryList.stream().map(CrmBaseIndustry::getIndustryId)
                    .filter(industryId -> !Objects.equals(industryId, NumberConstants.LONG_ZERO))
                    .toList();
            Map<Long, String> industryMap = Maps.newHashMap();
            if (CollUtil.isNotEmpty(industryIds)) {
                List<ProductMainIndustry> productMainIndustryList = productMainIndustryService.listByIds(industryIds);
                industryMap.putAll(
                        productMainIndustryList.stream().collect(Collectors.toMap(ProductMainIndustry::getIndustryId,
                                ProductMainIndustry::getName))
                );
            }
            for (CrmBaseIndustry pdBaseIndustry : industryList) {
                if (Objects.equals(pdBaseIndustry.getIndustryId(), NumberConstants.LONG_ZERO)) {
                    crmCustomerDetailRespVo.addIndustryId(null);
                    crmCustomerDetailRespVo.addIndustryName(StringUtils.EMPTY);
                    continue;
                }
                crmCustomerDetailRespVo.addIndustryId(industryMap.containsKey(pdBaseIndustry.getIndustryId())
                        ? pdBaseIndustry.getIndustryId() : NumberConstants.LONG_ZERO);
                crmCustomerDetailRespVo.addIndustryName(
                        industryMap.getOrDefault(pdBaseIndustry.getIndustryId(), StringUtils.EMPTY));
            }

            Map<String, Object> baseDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.ID_TYPE);
            // 证件类型名称
            crmCustomerDetailRespVo.setCertificatesTypeName((String) baseDataMap.getOrDefault(
                    String.valueOf(crmCustomerDetailRespVo.getCertificatesType()), StringUtils.EMPTY));

            baseDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.PORT);
            crmCustomerDetailRespVo.setHarboursName((String) baseDataMap.getOrDefault(
                    String.valueOf(crmCustomerDetailRespVo.getHarbours()), StringUtils.EMPTY));
            return crmCustomerDetailRespVo;
        }
        return null;
    }

    /**
     * 根据客户id集合查询客户明细信息
     *
     * @param customerIds 客户id集合
     * @return 客户明细信息
     */
    public List<CrmCustomerDetail> getCustomerDetailByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return new ArrayList<>();
        }
        CrmCustomerDetailSelVo crmCustomerDetail = new CrmCustomerDetailSelVo();
        crmCustomerDetail.setCustomerIds(customerIds);
        return baseMapper.selectByCrmCustomerDetailDTO(crmCustomerDetail);
    }

    /**
     * 根据客户id集合删除客户信息
     *
     * @param customerIds 客户主键集合
     */
    public void deleteByCustomerIds(List<Long> customerIds) {
        CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
        crmCustomerDetail.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
        baseMapper.updateByCustomerIdSelective(crmCustomerDetail, customerIds);
        crmCustomerWebsiteCleanService.deleteByCustomerIds(customerIds);
        // 删除主营行业
        crmBaseIndustryService.removeBatchByCustomerIds(customerIds);
    }

    /**
     * 根据客户集合获取国家信息
     *
     * @param customerIds 客户id集合
     * @return 客户对应的国家信息
     */
    public Map<Long, CrmCustomerDetail> getCountryNameByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Maps.newHashMap();
        }
        List<CrmCustomerDetail> countryInfos = baseMapper.selectCountryNameByCustomerIds(customerIds);
        return countryInfos.stream().collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, Function.identity()));
    }

    /**
     * 新增/修改 数据校验
     *
     * @param detail 客户明细信息
     * @return 是否有错
     */
    public BaseResult<Object> checkCustomerUniquenessData(CrmCustomerDetailReqVo detail, List<String> conflictFieldsList, SecurityUserInfo user) {
        if (StrUtil.isBlank(detail.getWebsite()) && StrUtil.isBlank(detail.getTelephone())
                && StrUtil.isBlank(detail.getCertificatesNo())) {
            return null;
        }
        // 处理网址
        handleWebsite(detail);

        // 重复网址校验
        ErrorCodeModel errorCodeModel = handlerDuplicateData(detail);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 校验当前组织下客户明細的数据
        List<CrmCustomerDetail> list = baseMapper.countData(user.getOrgId(), detail);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return checkCustomerData(list, detail, conflictFieldsList);
    }

    /**
     * 根据客户id更新客户备注信息
     *
     * @param customerIds 客户id集合
     */
    public void updateRemarkByCustomerId(List<Long> customerIds) {
        String remark = "合并删除";
        LambdaUpdateWrapper<CrmCustomerDetail> updateWrapper = new LambdaUpdateWrapper<CrmCustomerDetail>()
                .set(CrmCustomerDetail::getRemarks, remark)
                .in(CrmCustomerDetail::getCustomerId, customerIds);
        update(updateWrapper);
    }

    /**
     * 数据校验
     *
     * @param list   查询出的结果数据
     * @param detail 明细信息
     * @return 是否有错
     */
    private BaseResult<Object> checkCustomerData(List<CrmCustomerDetail> list, CrmCustomerDetailReqVo detail, List<String> conflictFieldsList) {
        // 证件号
        if (StringUtils.isNotBlank(detail.getCertificatesNo()) && CollUtil.isNotEmpty(conflictFieldsList) &&
                conflictFieldsList.contains(CustomerConflictFieldEnum.CERTIFICATES_NO.getFieldCode())
                && list.stream().map(CrmCustomerDetail::getCertificatesNo)
                .anyMatch(o -> StringUtils.equals(o, detail.getCertificatesNo()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_CERTIFICATES_NO_EXISTS);
        }
        // 公司网址
        if (StringUtils.isNotBlank(detail.getWebsite()) && CollUtil.isNotEmpty(conflictFieldsList) &&
                conflictFieldsList.contains(CustomerConflictFieldEnum.WEBSITE.getFieldCode())) {
            List<String> splitWebsites = detail.getSplitWebsites();

            // 和其他客户的网址进行过滤
            for (CrmCustomerDetail crmCustomerDetail : list) {
                if (StringUtils.isBlank(crmCustomerDetail.getWebsite())) {
                    continue;
                }
                List<String> websiteList = getSplitWebsites(crmCustomerDetail.getWebsite());
                if (websiteList.stream().anyMatch(splitWebsites::contains)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_WEBSITE_EXISTS);
                }
            }
        }
        // 公司总机
        if (StringUtils.isNotBlank(detail.getTelephone()) && CollUtil.isNotEmpty(conflictFieldsList) &&
                conflictFieldsList.contains(CustomerConflictFieldEnum.TELEPHONE.getFieldCode()) &&
                list.stream().map(CrmCustomerDetail::getTelephone).filter(StringUtils::isNotBlank)
                        .anyMatch(o -> StringUtils.equals(o, detail.getTelephone()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_TELEPHONE_EXISTS);
        }
        return null;
    }

    public void physicsDeleteByCustomerIds(List<Long> batchIds) {
        baseMapper.physicsDeleteByCustomerIds(batchIds);
        crmCustomerWebsiteCleanService.deleteByCustomerIds(batchIds);
    }

    /**
     * 处理公司网址
     *
     * @param detail 客户明细
     */
    private void handleWebsite(CrmCustomerDetailReqVo detail) {
        if (StringUtils.isNotBlank(detail.getWebsite())) {
            String replace = detail.getWebsite().toLowerCase().replace("；", ";");
            detail.setWebsite(replace);
            detail.setSplitWebsites(getSplitWebsites(replace));
        }
    }

    /**
     * 获取域名或者网址的正则表达式
     */
    private static final String URL_REGEX = "^(?:(?:https?|ftp):\\/\\/)?(?:www\\.)?([\\w.-]+|\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})(:\\d+)?(\\/.*)?";

    /**
     * 获取域名或者网址
     *
     * @param website 网站地址
     * @return 域名或者网址
     */
    public static List<String> getSplitWebsites(String website) {
        if (StringUtils.isBlank(website)) {
            return Lists.newArrayList();
        }
        website = website.toLowerCase().replace("；", ";");
        String[] websiteArray = website.split(";");
        List<String> splitWebsites = new ArrayList<>();
        for (String websiteTmp : websiteArray) {
            if (StringUtils.isBlank(websiteTmp)) {
                continue;
            }
            Pattern pattern = Pattern.compile(URL_REGEX);
            Matcher matcher = pattern.matcher(websiteTmp);
            if (matcher.find()) {
                String domain = matcher.group(1);
                String port = matcher.group(2) != null ? matcher.group(2) : "";
                String path = matcher.group(3) != null ? matcher.group(3) : "";
                String websiteHandler = domain + port + path;
                if (StringUtils.isBlank(websiteHandler)) {
                    continue;
                }
                websiteHandler = websiteHandler.replaceAll("\\/+$", "").trim();
                splitWebsites.add(websiteHandler);
            } else {
                String websiteHandler = websiteTmp.replaceAll("\\/+$", "").trim();
                splitWebsites.add(websiteHandler);
            }
        }
        return splitWebsites;
    }


    /**
     * 处理网址
     *
     * @param detail 当前客户网址过滤
     * @return 处理后的网址
     */
    private ErrorCodeModel handlerDuplicateData(CrmCustomerDetailReqVo detail) {
        // 当前网址重复数据过滤
        List<String> splitWebsites = detail.getSplitWebsites();
        if (CollUtil.isEmpty(splitWebsites)) {
            return null;
        }
        Set<String> duplicateDataFilter = splitWebsites.stream().collect(Collectors.toSet());
        if (duplicateDataFilter.size() != splitWebsites.size()) {
            return CustomerErrorCode.CUSTOMER_DETAIL_WEBSITE_EXISTS;
        }
        return null;
    }

    public static void main(String[] args) {
        System.out.println(getSplitWebsites("http://"));
    }
}
