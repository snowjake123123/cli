package com.huake.erp.co.service;

import com.huake.erp.co.dao.CoTaskManageMapper;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 任务查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.TASK)
@Service
public class CoTaskManagePermissionQueryService extends AbstractOrderQueryService<CoTaskManageMapper, CoTaskManage>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        pageReqVo.setOrgId(permissionVo.getOrgId());
        pageReqVo.setCurrentUserId(permissionVo.getUserId());
        pageReqVo.setTaskId(permissionVo.getOrderId());
        pageReqVo.setCategory(0);
        pageReqVo.setUserIdsPermission(permissionVo.getUserIdsPermission());
        return baseMapper.isPanoramaPermission(pageReqVo);
    }
}
