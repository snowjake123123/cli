package com.huake.erp.co.service;

import com.huake.erp.co.dao.CoTaskTemplateMapper;
import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.vo.req.task.CoTaskTemplatePageReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 任务模板查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.TASK_TEMPLATE)
@Service
public class CoTaskTemplatePermissionQueryService extends AbstractOrderQueryService<CoTaskTemplateMapper, CoTaskTemplate>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        CoTaskTemplatePageReqVo pageReqVo = new CoTaskTemplatePageReqVo();
        pageReqVo.setOrgId(permissionVo.getOrgId());
        pageReqVo.setCurrentUserId(permissionVo.getUserId());
        pageReqVo.setTaskTemplateIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(pageReqVo);
    }
}
