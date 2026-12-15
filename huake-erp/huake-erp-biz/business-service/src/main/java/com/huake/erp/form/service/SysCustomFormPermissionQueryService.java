package com.huake.erp.form.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.form.dao.SysCustomFormMapper;
import com.huake.erp.form.entity.SysCustomForm;
import com.huake.erp.form.vo.req.SysCustomFormPageReqVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Set;

/**
 * 自定义表单权限校验
 *
 * @author heyangyang
 * @since 2026-07-27
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CUSTOM_FORM)
@Service
public class SysCustomFormPermissionQueryService extends AbstractOrderQueryService<SysCustomFormMapper, SysCustomForm>
        implements IPanoramaService {

    @Resource
    private SysCustomFormService sysCustomFormService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> maintainerReachUserIds = sysCustomFormService.getMaintainerReachUserIds(simpleUser);
        return baseMapper.isPanoramaPermission(permissionVo.getOrderId(), simpleUser.getOrgId(), new SysCustomFormPageReqVo(), maintainerReachUserIds);
    }
}
