package com.huake.erp.crm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.vo.req.CrmCustomerImportVo;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.product.service.ProductMainIndustryService;
import com.huake.erp.product.vo.resp.ProductIndustryPageRespVo;
import com.huake.erp.system.service.MAuxiliaryService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * @author wangkai
 * @since 2023-03-21
 */
@Component
@Slf4j
public class CrmCustomImportValidUtil extends ExcelImportValidUtil<CrmCustomerImportVo> {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private ProductMainIndustryService productMainIndustryService;
    @Resource
    private MAuxiliaryService mAuxiliaryService;

    @Override
    public BaseResult<Object> valid(CrmCustomerImportVo data) {
        return validRequired(data);
    }


    /**
     * 校验必填项 与 字段内容是否符合要求
     *
     * @param data 数据
     * @return 校验结果
     */
    private BaseResult<Object> validRequired(CrmCustomerImportVo data) {
        StringBuilder msg = new StringBuilder();
        //客户编码
        validStr(data.getCustomerCode(), "客户编码", LENGTH_10, msg);
        //客户名称
        validStr(data.getCustomerName(), "客户名称", LENGTH_20, msg);
        //客户简称
        msg.append(validLength(data.getCustomerShortName(), "客户简称", LENGTH_10).getMsg());
        data.setCustomerShortName(CharSequenceUtil.blankToDefault(data.getCustomerShortName(), ""));
        //成交状态
        vDealStatus(data, msg);
        //分管人
        vChargeUser(data, msg);
        //国家
        vCountries(data, msg);
        //经营地址
        validStr(data.getBusinessAddress(), "经营地址", LENGTH_50, msg);
        //邮政编码
        validStr(data.getPostCode(), "邮政编码", LENGTH_20, msg);
        //公司网址
        validStr(data.getWebsite(), "公司网址", LENGTH_50, msg);
        //证件类型
        vCertificatesType(data, msg);
        //证件号
        validStr(data.getCertificatesNo(), "证件号", LENGTH_50, msg);
        //收款条件
        vCollectionTerms(data, msg);
        //收款日期-收款天数
        vCollectionDate(data, msg);
        //收款日期-所付款项
        vMonth(data, msg);
        //账期 天数
        vPaymentDays(data, msg);
        //信用额度
        vCreditLine(data, msg);
        //客户来源
        vCustomerSource(data, msg);
        //客户等级
        vCustomerLevel(data, msg);
        //客户类型
        vCustomerType(data, msg);
        //业务类型
        vBusinessType(data, msg);
        //关注产品
        validStr(data.getFocusProduct(), "关注产品", null, msg);
        //主营行业
        vIndustry(data, msg);

        if (msg.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.importFail(msg.toString());
    }

    /**
     * 主营行业
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vIndustry(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getIndustryName(), "主营行业", null, msg)) {
            return;
        }
        List<ProductIndustryPageRespVo> industries = productMainIndustryService.industries().getData();
        data.setIndustryIds(
                industries.stream()
                        .filter(inds -> inds.getName().equals(data.getIndustryName()))
                        .map(ProductIndustryPageRespVo::getIndustryId)
                        .toList());
    }

    /**
     * 业务类型
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vBusinessType(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getBusinessTypeText(), "业务类型", null, msg)) {
            return;
        }
        Map<Long, Object> sourceMap = mAuxiliaryService.auxiliaryDataMap(AuxiliaryConstants.BUSINESS_TYPE);
        data.setBusinessType(MapUtil.inverse(sourceMap).get(data.getBusinessTypeText()));
    }


    /**
     * 客户类型
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCustomerType(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCustomerTypeNameText(), "客户类型", null, msg)) {
            return;
        }
        Map<String, String> customerTypeMap = DictUtils.selectDictByType(
                DictDataEnum.CRM_CUSTOMER_TYPE.getDictType());
        data.setCustomerTypeName(MapUtil.inverse(customerTypeMap).get(data.getCustomerTypeNameText()));
    }

    /**
     * 客户等级
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCustomerLevel(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCustomerLevel(), "客户等级", null, msg)) {
            return;
        }
        data.setCustomerLevelInt(
                Arrays.stream(CustomerLevelEnum.values())
                        .filter(levelEnum ->
                                levelEnum.getLevel()
                                        .equals(
                                                data.getCustomerLevel().replace("级", "")))
                        .findFirst()
                        .orElse(CustomerLevelEnum.FIVE)
                        .getValue());
    }

    /**
     * 客户来源
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCustomerSource(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCustomerSource(), "客户来源", null, msg)) {
            return;
        }
        Map<Long, String> auxiliaryMap = sysAuxiliaryService.customerSourceMap();
        data.setCustomerSourceId(MapUtil.inverse(auxiliaryMap).get(data.getCustomerSource()));
    }

    /**
     * 信用额度
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCreditLine(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCreditLineText(), "信用额度", LENGTH_10, msg)) {
            return;
        }
        if (!CharSequenceUtil.isNumeric(data.getCreditLineText())) {
            msg.append("; 信用额度 必须是整数");
        } else {
            data.setCreditLine(new BigDecimal(data.getCreditLineText()));
        }
    }

    /**
     * 账期
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vPaymentDays(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getPaymentDaysText(), "账期", LENGTH_3, msg)) {
            return;
        }
        if (!CharSequenceUtil.isNumeric(data.getPaymentDaysText())) {
            msg.append("; 账期 必须是整数");
        } else {
            data.setPaymentDays(Integer.valueOf(data.getPaymentDaysText()));
        }
    }

    /**
     * 所付款项
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vMonth(CrmCustomerImportVo data, StringBuilder msg) {
        if (!("上月".equals(data.getMonthText()) || "本月".equals(data.getMonthText()))) {
            msg.append("; 收款日期-所付款项 填写错误");
        } else {
            Map<String, String> monthMap = DictUtils.selectDictByType(
                    DictDataEnum.CRM_CUSTOMER_DATE_COLLECTION.getDictType());
            data.setMonth(Integer.parseInt(MapUtil.inverse(monthMap).get(data.getMonthText())));
        }
    }

    /**
     * 收款日期 - 收款天数
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCollectionDate(CrmCustomerImportVo data, StringBuilder msg) {
        if (!CharSequenceUtil.isNumeric(data.getCollectionDateText())) {
            msg.append("; 收款日期-每月()日 必须是整数");
        } else {
            data.setCollectionDate(Integer.valueOf(data.getCollectionDateText()));
        }
    }

    /**
     * 收款条件
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCollectionTerms(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCollectionTermsText(), "收款条件", null, msg)) {
            return;
        }
        Map<String, String> paymentTermsMap = DictUtils
                .selectDictByType(DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType());
        data.setCollectionTerms(MapUtil.inverse(paymentTermsMap).get(data.getCollectionTermsText()));
    }

    /**
     * 证件类型
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCertificatesType(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCertificatesTypeText(), "证件类型", LENGTH_20, msg)) {
            return;
        }
        Map<String, Object> certificatesTypeMap = sysBaseDataService.baseDataMap(BaseDataTypeConstants.ID_TYPE);
        data.setCertificatesType(Long.valueOf(MapUtil.inverse(certificatesTypeMap).get(data.getCertificatesTypeText())));
    }

    /**
     * 分管人
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vChargeUser(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getChargeUser(), "分管人", null, msg)) {
            return;
        }
        String[] chargeUserNoArr = data.getChargeUser().split(",");
        List<String> chargeUserNoList = Arrays.asList(chargeUserNoArr);
        if (CollUtil.isEmpty(chargeUserNoList)) {
            msg.append("; 分管人不存在");
        }
        SysUser user = SecurityUtil.getUser();
        List<SysUser> chargeUserList = sysUserService.getUserByOrgAndNoList(
                user.getOrgId(), chargeUserNoList);
        data.setChargeUserIds(chargeUserList.stream()
                .map(SysUser::getUserId)
                .toList());
    }

    /**
     * 成交状态
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vDealStatus(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getDealStatusText(), "成交状态", null, msg)) {
            return;
        }
        Map<String, String> dealStatusMap = DictUtils.selectDictByType(
                DictDataEnum.CRM_DEAL_STATUS.getDictType());
        data.setDealStatus(MapUtil.inverse(dealStatusMap).get(data.getDealStatusText()));
    }

    /**
     * 校验国家
     *
     * @param data 数据
     * @param msg  失败提示信息
     */
    private void vCountries(CrmCustomerImportVo data, StringBuilder msg) {
        if (!validStr(data.getCountryName(), "国家", null, msg)) {
            return;
        }
        List<DownInfoListVo> countries = sysGeographicalAreaService.getBaseMapper().getAllCountries(data.getCountryName());
        List<DownInfoListVo> filterCountry = countries.stream()
                .filter(o -> o.getValue().equals(data.getCountryName()))
                .toList();
        if (CollUtil.isEmpty(filterCountry)) {
            msg.append("国家名不存在");
            return;
        }
        if (filterCountry.size() > 1) {
            msg.append("国家名存在多个");
            return;
        }
        data.setCountryId(filterCountry.get(0).getId().intValue());
    }

    /**
     * 校验Str参数
     *
     * @param value      参数值
     * @param colName    列名
     * @param length     长度
     * @param strBuilder 信息
     * @return 信息
     */
    public boolean validStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> r1 = validEmpty(value, colName);
        BaseResult<Object> r2 = validLength(value, colName, length);
        if (!r1.isSuccess()) {
            strBuilder.append(r1.getMsg());
        }
        if (!r2.isSuccess()) {
            strBuilder.append(r2.getMsg());
        }
        return r1.isSuccess() && r2.isSuccess();
    }
}
