package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerConflictConfigMapper;
import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.vo.req.CrmCustomerConflictFieldCheckReqVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 客户冲突配置服务
 *
 * @author lwk
 * @since 2026-02-25
 */
@Service
public class CrmCustomerConflictConfigService extends ServiceImpl<CrmCustomerConflictConfigMapper, CrmCustomerConflictConfig> {

    @Resource
    private CrmCustomerConflictCheckService crmCustomerConflictCheckService;

    /**
     * 获取当前组织的冲突配置
     *
     * @return 冲突配置响应
     */
    public CrmCustomerConflictConfig getCurrentConfig() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return getConflictConfig(user.getOrgId(), user.getTenantId());
    }

    /**
     * 保存冲突配置（含冲突检测）
     *
     * @param conflictFields 冲突字段
     * @return 操作结果
     */
    public BaseResult<Object> saveConfig(List<String> conflictFields) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        String conflictFieldsStr = null;
        if (CollUtil.isNotEmpty(conflictFields)) {
            conflictFieldsStr = StrUtil.join(",", conflictFields);
        }
        // 查询冲突配置
        CrmCustomerConflictConfig config = getOne(new LambdaQueryWrapper<CrmCustomerConflictConfig>()
                .eq(CrmCustomerConflictConfig::getOrgId, orgId));
        if (Objects.isNull(config)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 更新
        config.setConflictFields(conflictFieldsStr);
        config.setUpdateTime(new Date());
        config.setUpdateBy(user.getUserId());
        baseMapper.updateById(config);
        // 删除缓存
        String realKey = RedisDataKeyEnum.CRM_CONFLICT_CONFIG.getRealKey(tenantId, orgId);
        RedisUtil.delete(realKey);
        return BaseResult.ofSuccess(config);
    }

    /**
     *
     * 检查字段值是否冲突
     *
     * @param reqVo 请求参数
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> checkSingleFieldConflict(CrmCustomerConflictFieldCheckReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        String fieldCode = reqVo.getField();
        String fieldValue = reqVo.getValue();
        Long excludeCustomerId = reqVo.getCustomerId();
        CustomerConflictFieldEnum fieldEnum = CustomerConflictFieldEnum.getByFieldCode(fieldCode);
        if (Objects.isNull(fieldEnum)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONFLICT_FIELD_NOT_FOUND);
        }
        if (Objects.isNull(fieldValue)) {
            return BaseResult.ofSuccess(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 获取配置
        CrmCustomerConflictConfig currentConfig = getCurrentConfig();
        if (Objects.isNull(currentConfig)) {
            return BaseResult.ofSuccess(false);
        }
        String conflictFields = currentConfig.getConflictFields();
        if (StrUtil.isBlank(conflictFields)) {
            return BaseResult.ofSuccess(false);
        }
        List<String> configFields = StrUtil.split(conflictFields, ",");
        if (CollUtil.isEmpty(configFields)) {
            return BaseResult.ofSuccess(false);
        }
        if (!configFields.contains(fieldCode)) {
            return BaseResult.ofSuccess(false);
        }
        boolean isConflict = isFieldConflict(fieldEnum, fieldValue, excludeCustomerId, orgId);
        return BaseResult.ofSuccess(isConflict);
    }

    /**
     * 检查字段值是否冲突（供其他服务调用）
     *
     * @param conflictFieldEnum 字段枚举
     * @param fieldValue        字段值
     * @param excludeCustomerId 排除的客户ID
     * @param orgId             组织ID
     * @return 是否存在冲突
     */
    public boolean isFieldConflict(CustomerConflictFieldEnum conflictFieldEnum, String fieldValue, Long excludeCustomerId, Long orgId) {
        return crmCustomerConflictCheckService.isFieldConflict(conflictFieldEnum.getFieldCode(), fieldValue, excludeCustomerId, orgId);
    }

    public CrmCustomerConflictConfig getConflictConfig(Long orgId, Long tenantId) {
        String realKey = RedisDataKeyEnum.CRM_CONFLICT_CONFIG.getRealKey(tenantId, orgId);
        if (RedisUtil.hasKey(realKey)) {
            // 从redis中获取配置
            return RedisUtil.strGet(realKey);
        } else {
            // 从数据库获取配置
            CrmCustomerConflictConfig crmCustomerConflictConfig = getOne(new LambdaQueryWrapper<CrmCustomerConflictConfig>()
                    .eq(CrmCustomerConflictConfig::getOrgId, orgId)
                    .eq(CrmCustomerConflictConfig::getTenantId, tenantId));
            if (Objects.nonNull(crmCustomerConflictConfig)) {
                // 存到redis中
                RedisUtil.strSet(realKey, crmCustomerConflictConfig);
            }
            return crmCustomerConflictConfig;
        }
    }

    @ReflectionMethod
    public void initCrmConflictConfig(Long tenantId, Long orgId) {
        CrmCustomerConflictConfig config = new CrmCustomerConflictConfig();
        config.setConflictFields(CustomerConflictFieldEnum.ALL_FIELD_CODES_STR);
        config.setOrgId(orgId);
        config.setTenantId(tenantId);
        config.setCreateBy(CommonConstants.SYSTEM_BY);
        config.setCreateTime(new Date());
        config.setUpdateBy(CommonConstants.SYSTEM_BY);
        config.setUpdateTime(new Date());
        config.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        baseMapper.insert(config);
    }
}