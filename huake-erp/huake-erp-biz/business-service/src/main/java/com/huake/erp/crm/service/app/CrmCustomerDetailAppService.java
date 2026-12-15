package com.huake.erp.crm.service.app;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmCustomerDetailAppMapper;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerWebsiteCleanService;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailSelVo;
import com.huake.erp.crm.vo.resp.app.CrmCustomerDetailAppRespVo;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 客户详情
 *
 * @author heyangyang
 * @since 2024-01-29
 */

@Service
public class CrmCustomerDetailAppService extends ServiceImpl<CrmCustomerDetailAppMapper, CrmCustomerDetail> {

    @Resource
    private CrmBaseIndustryAppService crmBaseIndustryAppService;
    @Resource
    private ProductMainIndustryAppService productMainIndustryAppService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private CrmCustomerWebsiteCleanService crmCustomerWebsiteCleanService;


    /**
     * 根据客户id获取客户详情
     *
     * @param customerId 客户id
     * @return 客户详情
     */
    public CrmCustomerDetailAppRespVo getCustomerDetailByCustomerId(Long customerId) {
        CrmCustomerDetailSelVo crmCustomerDetail = new CrmCustomerDetailSelVo();
        crmCustomerDetail.setCustomerId(customerId);
        List<CrmCustomerDetail> crmCustomerDetails = baseMapper.selectByCrmCustomerDetailDTO(crmCustomerDetail);
        if (CollUtil.isNotEmpty(crmCustomerDetails) && crmCustomerDetails.size() == 1) {
            CrmCustomerDetailAppRespVo crmCustomerDetailRespVo = new CrmCustomerDetailAppRespVo();
            BeanUtil.copyProperties(crmCustomerDetails.get(0), crmCustomerDetailRespVo);

            List<CrmBaseIndustry> industryList =
                    crmBaseIndustryAppService.getIndustryIdByCustomerIds(Collections.singletonList(customerId));
            List<Long> industryIds = industryList.stream().map(CrmBaseIndustry::getIndustryId)
                    .filter(industryId -> !Objects.equals(industryId, NumberConstants.LONG_ZERO))
                    .toList();
            crmCustomerDetailRespVo.setIndustryList(Lists.newArrayList());
            if (CollUtil.isNotEmpty(industryIds)) {
                List<ProductMainIndustry> productMainIndustries = productMainIndustryAppService.listByIds(industryIds);
                productMainIndustries.sort((o1, o2) -> {
                    int index1 = industryIds.indexOf(o1.getIndustryId());
                    int index2 = industryIds.indexOf(o2.getIndustryId());
                    return (index1 == -1 || index2 == -1) ? (index2 - index1) : (index1 - index2);
                });

                List<ProductMainIndustry> industries = productMainIndustries.stream().map(industry -> {
                    ProductMainIndustry productMainIndustry = new ProductMainIndustry();
                    productMainIndustry.setIndustryId(industry.getIndustryId());
                    productMainIndustry.setName(industry.getName());
                    return productMainIndustry;
                }).toList();
                crmCustomerDetailRespVo.setIndustryList(industries);
            }

            Map<String, Object> baseDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.ID_TYPE);
            // 证件类型名称
            if (Objects.nonNull(crmCustomerDetailRespVo.getCertificatesType()) && CollUtil.isNotEmpty(baseDataMap)) {
                crmCustomerDetailRespVo.setCertificatesTypeName((String) baseDataMap.getOrDefault(
                        crmCustomerDetailRespVo.getCertificatesType().toString(), StringUtils.EMPTY));
            } else {
                crmCustomerDetailRespVo.setCertificatesTypeName(StringUtils.EMPTY);
            }


            Map<String, Object> portDataMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.PORT);

            //常用港口名称
            if (Objects.nonNull(crmCustomerDetailRespVo.getHarbours()) && CollUtil.isNotEmpty(portDataMap)) {
                crmCustomerDetailRespVo.setHarboursName((String) portDataMap.getOrDefault(
                        crmCustomerDetailRespVo.getHarbours().toString(), StringUtils.EMPTY));
            } else {
                crmCustomerDetailRespVo.setHarboursName(StringUtils.EMPTY);
            }
            return crmCustomerDetailRespVo;
        }
        return null;
    }

    /**
     * 根据客户id获取客户详情id
     *
     * @param customerId 客户id
     * @return 客户详情id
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
     * 校验客户详情数据是否唯一
     *
     * @param customerId 客户id
     * @param detail     客户详情
     * @return 校验结果
     */
    public BaseResult<Object> checkCustomerUniquenessData(Long customerId, CrmCustomerDetailReqVo detail, SecurityUserInfo user) {
        // 校验当前组织下客户明細的数据
        List<CrmCustomerDetail> list = baseMapper.countData(user.getOrgId(), detail);
        if (CollUtil.isEmpty(list)) {
            return null;
        }

        if (Objects.nonNull(customerId)) {
            list = list.stream()
                    .filter(o -> !Objects.equals(o.getCustomerId(), customerId))
                    .toList();
        }
        return checkCustomerData(list, detail);
    }

    /**
     * 更新客户详细信息
     *
     * @param crmCustomerDetailReqVo 客户详细信息
     * @return 更新的客户详细信息的数量
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer update(CrmCustomerDetailReqVo crmCustomerDetailReqVo) {
        CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
        BeanUtil.copyProperties(crmCustomerDetailReqVo, crmCustomerDetail);
        crmCustomerDetail.setUpdateBy(SecurityUtil.getUser().getUserId());

        // 更新主营行业信息
        crmBaseIndustryAppService.edit(crmCustomerDetailReqVo.getCustomerId(), crmCustomerDetailReqVo.getIndustryIds());
        int result = baseMapper.updateByPrimaryKeySelective(crmCustomerDetail);
        crmCustomerWebsiteCleanService.replaceByCustomerIds(Collections.singletonList(crmCustomerDetailReqVo.getCustomerId()));
        return result;
    }

    /**
     * 数据校验
     *
     * @param list   查询出的结果数据
     * @param detail 明细信息
     * @return 是否有错
     */
    private BaseResult<Object> checkCustomerData(List<CrmCustomerDetail> list, CrmCustomerDetailReqVo detail) {
        if (StringUtils.isNotBlank(detail.getCertificatesNo())
                && list.stream().map(CrmCustomerDetail::getCertificatesNo)
                .anyMatch(o -> StringUtils.equals(o, detail.getCertificatesNo()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_CERTIFICATES_NO_EXISTS);
        }

        if (StringUtils.isNotBlank(detail.getWebsite()) && list.stream().map(CrmCustomerDetail::getWebsite)
                .filter(StringUtils::isNotBlank)
                .anyMatch(o -> StringUtils.equals(o, detail.getWebsite()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_WEBSITE_EXISTS);
        }

        if (StringUtils.isNotBlank(detail.getTelephone()) && list.stream().map(CrmCustomerDetail::getTelephone)
                .filter(StringUtils::isNotBlank)
                .anyMatch(o -> StringUtils.equals(o, detail.getTelephone()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_TELEPHONE_EXISTS);
        }
        return null;
    }

    @Transactional(rollbackFor = Exception.class)
    public Integer insert(CrmCustomerDetailReqVo crmCustomerDetailReqVo) {
        CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
        BeanUtil.copyProperties(crmCustomerDetailReqVo, crmCustomerDetail);
        int result = baseMapper.insert(crmCustomerDetail);
        crmCustomerWebsiteCleanService.replaceByCustomerIds(Collections.singletonList(crmCustomerDetailReqVo.getCustomerId()));

        // 主营行业新增
        crmBaseIndustryAppService.insert(crmCustomerDetailReqVo.getCustomerId(), crmCustomerDetailReqVo.getIndustryIds());
        return result;
    }
}
