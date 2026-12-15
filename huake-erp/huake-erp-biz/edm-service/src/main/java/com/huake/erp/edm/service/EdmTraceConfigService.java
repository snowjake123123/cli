package com.huake.erp.edm.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmTraceConfigMapper;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmTraceConfig;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

/**
 * 邮件追踪开关
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Service
public class EdmTraceConfigService extends ServiceImpl<EdmTraceConfigMapper, EdmTraceConfig> implements IService<EdmTraceConfig> {


    public EdmTraceConfig querySwitch(Long orgId) {
        return baseMapper.querySwitch(orgId);
    }

    public EdmTraceConfig querySwitch() {
        return querySwitch(SecurityUtil.getUser().getOrgId());
    }

    public BaseResult<EdmTraceConfig> upsert(Boolean traceSwitch) {
        SecurityUserInfo user = SecurityUtil.getUser();
        EdmTraceConfig traceConfig = querySwitch(user.getOrgId());
        if (traceConfig == null) {
            traceConfig = new EdmTraceConfig();
            traceConfig.setOrgId(user.getOrgId());
            traceConfig.setTenantId(user.getTenantId());
        }
        traceConfig.setTraceSwitch(traceSwitch);
        super.saveOrUpdate(traceConfig);
        return BaseResult.ofSuccess(traceConfig);
    }

}
