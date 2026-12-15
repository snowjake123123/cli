package com.huake.erp.user.service;

import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.user.dao.SysPostMapper;
import com.huake.erp.user.entity.SysPost;
import org.springframework.stereotype.Service;

/**
 * 部门查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ORG_POST)
@Service
public class SysPostPermissionQueryService extends AbstractOrderQueryService<SysPostMapper, SysPost> {
}
