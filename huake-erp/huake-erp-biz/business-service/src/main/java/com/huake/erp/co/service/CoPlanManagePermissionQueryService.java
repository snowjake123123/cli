package com.huake.erp.co.service;

import com.huake.erp.co.dao.CoPlanManageMapper;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 计划管理查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PLAN_MANAGE)
@Service
public class CoPlanManagePermissionQueryService extends AbstractOrderQueryService<CoPlanManageMapper, CoPlanManage>
        implements IPanoramaService {


    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        CoPlanManagePageReqVo pageReqVo = new CoPlanManagePageReqVo();
        pageReqVo.setOrgId(permissionVo.getOrgId());
        pageReqVo.setCurrentUserId(permissionVo.getUserId());
        pageReqVo.setPlanId(permissionVo.getOrderId());
        pageReqVo.setCategory(0);
        pageReqVo.setTab(1);
        pageReqVo.setUserIdsPermission(permissionVo.getUserIdsPermission());
        return baseMapper.isPanoramaPermission(pageReqVo);
    }
}
