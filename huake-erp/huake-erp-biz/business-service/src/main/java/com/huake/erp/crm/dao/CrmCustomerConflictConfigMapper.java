package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.vo.resp.CrmDuplicateCustomerScanItemVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictItemVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户冲突配置Mapper
 *
 * @author lwk
 * @since 2026-02-25
 */
@Mapper
public interface CrmCustomerConflictConfigMapper extends BaseMapper<CrmCustomerConflictConfig> {

    /**
     * 检测客户简称重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkCustomerShortNameConflict(@Param("orgId") Long orgId);

    /**
     * 检测公司网址重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkWebsiteConflict(@Param("orgId") Long orgId);

    /**
     * 检测公司总机重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkTelephoneConflict(@Param("orgId") Long orgId);

    /**
     * 检测证件号码重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkCertificatesNoConflict(@Param("orgId") Long orgId);

    /**
     * 检测联系邮箱重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkCommonMailConflict(@Param("orgId") Long orgId);

    /**
     * 检测备用邮箱重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkAlternativeMailConflict(@Param("orgId") Long orgId);

    /**
     * 检测联系电话重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkPhoneConflict(@Param("orgId") Long orgId);

    /**
     * 检测固定座机重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkLandlinePhoneConflict(@Param("orgId") Long orgId);

    /**
     * 检测工作电话重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkWorkPhoneConflict(@Param("orgId") Long orgId);

    /**
     * 检测WhatsApp重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkWhatsAppConflict(@Param("orgId") Long orgId);

    /**
     * 检测微信重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkWechatConflict(@Param("orgId") Long orgId);

    /**
     * 检测Trademanager重复
     *
     * @param orgId 组织ID
     * @return 冲突项列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerConflictItemVo> checkTradeManagerConflict(@Param("orgId") Long orgId);

    /**
     * 查询客户主表重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectBaseDuplicateScanItems(@Param("orgId") Long orgId,
                                                                      @Param("tenantId") Long tenantId);

    /**
     * 查询客户总机重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectTelephoneDuplicateScanItems(@Param("orgId") Long orgId,
                                                                           @Param("tenantId") Long tenantId);

    /**
     * 查询客户证件号重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectCertificatesNoDuplicateScanItems(@Param("orgId") Long orgId,
                                                                                 @Param("tenantId") Long tenantId);

    /**
     * 查询客户网址重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectWebsiteDuplicateScanItems(@Param("orgId") Long orgId,
                                                                         @Param("tenantId") Long tenantId);

    /**
     * 查询常用邮箱重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectCommonMailDuplicateScanItems(@Param("orgId") Long orgId,
                                                                            @Param("tenantId") Long tenantId);

    /**
     * 查询备用邮箱重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectAlternativeMailDuplicateScanItems(@Param("orgId") Long orgId,
                                                                                 @Param("tenantId") Long tenantId);

    /**
     * 查询联系人电话类扩展字段重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectContactPhoneTypeDuplicateScanItems(@Param("orgId") Long orgId,
                                                                                  @Param("tenantId") Long tenantId);

    /**
     * 查询联系人社交类扩展字段重复扫描明细
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 扫描明细
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateCustomerScanItemVo> selectContactSocialTypeDuplicateScanItems(@Param("orgId") Long orgId,
                                                                                   @Param("tenantId") Long tenantId);

    /**
     * 检测公司网址字段冲突（输入框失去焦点时）
     *
     * @param websiteList       网站列表
     * @param excludeCustomerId 排除的客户ID（修改时排除自己）
     * @param orgId             组织ID
     * @return 冲突客户列表
     */
    Long countWebsite(@Param("websiteList") List<String> websiteList,
                      @Param("excludeCustomerId") Long excludeCustomerId,
                      @Param("orgId") Long orgId);

    /**
     * 检测单个字段冲突（输入框失去焦点时）
     *
     * @param orgId             组织ID
     * @param fieldCode         字段编码
     * @param fieldValue        字段值
     * @param excludeCustomerId 排除的客户ID（修改时排除自己）
     * @return 冲突客户列表
     */
    Long countSingleField(@Param("orgId") Long orgId,
                          @Param("fieldCode") String fieldCode,
                          @Param("fieldValue") String fieldValue,
                          @Param("excludeCustomerId") Long excludeCustomerId);
}
