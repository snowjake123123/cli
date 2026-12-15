package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerConflictConfigMapper;
import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictItemVo;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 客户冲突校验服务
 *
 * @author lwk
 * @since 2026-02-25
 */
@Slf4j
@Service
public class CrmCustomerConflictCheckService extends ServiceImpl<CrmCustomerConflictConfigMapper, CrmCustomerConflictConfig> {

    @Resource
    private ImportProgressService importProgressService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;


    /**
     * 检测所有勾选字段的冲突
     *
     * @param conflictFields 冲突字段
     * @return 冲突检测结果
     */
    public BaseResult<Object> checkAllConflicts(List<String> conflictFields) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (CollUtil.isEmpty(conflictFields)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        String processKey = String.format(CommonCachePrefix.CRM_CHECK_CONFLICT, user.getTenantId(), orgId, user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    // 检测每个字段的冲突
                    for (String fieldCode : conflictFields) {
                        try {
                            CustomerConflictFieldEnum fieldEnum = CustomerConflictFieldEnum.getByFieldCode(fieldCode);
                            if (Objects.isNull(fieldEnum)) {
                                throw new ServiceException(CustomerErrorCode.CUSTOMER_CONFLICT_FIELD_NOT_FOUND);
                            }
                            List<CrmCustomerConflictItemVo> fieldConflicts = checkFieldConflict(fieldEnum, orgId);
                            if (CollUtil.isNotEmpty(fieldConflicts)) {
                                for (CrmCustomerConflictItemVo fieldConflict : fieldConflicts) {
                                    ImportValidatorResult ir = ImportValidatorResult.normal(JSON.toJSONString(fieldConflict));
                                    irList.add(ir);
                                    importProcess.setImportResultList(irList);
                                    importProgressService.setProgress(importProcess);
                                }
                            }
                        } catch (Exception e) {
                            log.error("客户冲突检测异常，跳过字段: {}", fieldCode, e);
                        }
                    }
                } catch (Exception e) {
                    log.error("客户冲突检测异常", e);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONFLICT_DOING_CHECK);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 检测单个字段的冲突
     *
     * @param fieldEnum 字段枚举
     * @param orgId     组织ID
     * @return 冲突项列表
     */
    public List<CrmCustomerConflictItemVo> checkFieldConflict(CustomerConflictFieldEnum fieldEnum, Long orgId) {
        return switch (fieldEnum) {
            case CUSTOMER_SHORT_NAME -> baseMapper.checkCustomerShortNameConflict(orgId);
            case WEBSITE -> baseMapper.checkWebsiteConflict(orgId);
            case TELEPHONE -> baseMapper.checkTelephoneConflict(orgId);
            case CERTIFICATES_NO -> baseMapper.checkCertificatesNoConflict(orgId);
            case COMMON_MAIL -> baseMapper.checkCommonMailConflict(orgId);
            case ALTERNATIVE_MAIL -> baseMapper.checkAlternativeMailConflict(orgId);
            case PHONE -> baseMapper.checkPhoneConflict(orgId);
            case LANDLINE_PHONE -> baseMapper.checkLandlinePhoneConflict(orgId);
            case WORK_PHONE -> baseMapper.checkWorkPhoneConflict(orgId);
            case WHATSAPP -> baseMapper.checkWhatsAppConflict(orgId);
            case WECHAT -> baseMapper.checkWechatConflict(orgId);
            case TRADE_MANAGER -> baseMapper.checkTradeManagerConflict(orgId);
        };
    }

    /**
     * 检测字段值是否冲突
     *
     * @param fieldCode         字段编码
     * @param fieldValue        字段值
     * @param excludeCustomerId 排除的客户ID
     * @param orgId             组织ID
     * @return 是否存在冲突
     */
    public boolean isFieldConflict(String fieldCode, String fieldValue, Long excludeCustomerId, Long orgId) {
        Long count;
        if (Objects.equals(fieldCode, CustomerConflictFieldEnum.WEBSITE.getFieldCode())) {
            List<String> websiteList = crmCustomerDetailService.getSplitWebsites(fieldValue);
            if (CollUtil.isEmpty(websiteList)) {
                return false;
            }
            count = baseMapper.countWebsite(websiteList, excludeCustomerId, orgId);
        } else {
            if (CustomerConflictFieldEnum.PHONE_CODE_LIST.contains(fieldCode)) {
                fieldValue = SysContactService.cleanContactPhone(fieldValue);
            }
            count = baseMapper.countSingleField(orgId, fieldCode, fieldValue, excludeCustomerId);
        }
        return count > 0;
    }

    public static void main(String[] args) {
        System.out.println(IdWorker.getId());
    }
}