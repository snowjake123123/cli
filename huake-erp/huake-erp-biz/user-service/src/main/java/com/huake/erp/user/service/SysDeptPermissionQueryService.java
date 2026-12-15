package com.huake.erp.user.service;

import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.entity.SysDept;
import org.springframework.stereotype.Service;

/**
 * 部门查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ORG_DEPT)
@Service
public class SysDeptPermissionQueryService extends AbstractOrderQueryService<SysDeptMapper, SysDept> {
}
