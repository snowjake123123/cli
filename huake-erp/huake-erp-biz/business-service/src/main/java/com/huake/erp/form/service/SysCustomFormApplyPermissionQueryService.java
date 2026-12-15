package com.huake.erp.form.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.form.dao.SysCustomFormApplyMapper;
import com.huake.erp.form.entity.SysCustomFormApply;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 我的申请服务权限类
 *
 * @author heyangyang
 * @since 2026-07-27
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CUSTOM_FORM_APPLY)
@Service
public class SysCustomFormApplyPermissionQueryService extends AbstractOrderQueryService<SysCustomFormApplyMapper, SysCustomFormApply>
        implements IPanoramaService {



    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
