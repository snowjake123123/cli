package com.huake.erp.co.service;

import com.huake.erp.co.dao.CoConferenceTemplateMapper;
import com.huake.erp.co.entity.CoConferenceTemplate;
import com.huake.erp.co.vo.req.CoConferenceTemplatePageReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 会议模板查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CONFERENCE_TEMPLATE)
@Service
public class CoConferenceTemplatePermissionQueryService extends AbstractOrderQueryService<CoConferenceTemplateMapper, CoConferenceTemplate>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        CoConferenceTemplatePageReqVo pageReqVo = new CoConferenceTemplatePageReqVo();

        pageReqVo.setOrgId(permissionVo.getOrgId());
        pageReqVo.setCurrentUserId(permissionVo.getUserId());
        pageReqVo.setTemplateIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(pageReqVo);
    }
}
