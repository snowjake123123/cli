package com.huake.erp.co.service;

import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;

/**
 * 会议查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billTypes = {BizSourceBillTypeEnum.CONFERENCE_RESERVATION, BizSourceBillTypeEnum.CONFERENCE})
@Service
public class CoConferenceMgtPermissionQueryService extends AbstractOrderQueryService<CoConferenceMgtMapper, CoConferenceBaseInfo>
        implements IPanoramaService {

    @Resource
    private CoConferenceMgtService conferenceMgtService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        CoConferenceReqVo reqVo = new CoConferenceReqVo();
        reqVo.setTab(1);
        reqVo.setCategory(0);
        reqVo.setIds(Collections.singletonList(permissionVo.getOrderId()));
        conferenceMgtService.setQueryParam(reqVo, permissionVo.getOrgId());
        return baseMapper.isPanoramaPermission(reqVo);
    }
}
