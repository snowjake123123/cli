package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrGradeLevelMapper;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

/**
 * 职级管理查询服务类
 *
 * @author heyangyang
 * @since 2026-07-29
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.GRADE_LEVEL)
@Service
public class HrGradeLevelPermissionQueryService extends AbstractOrderQueryService<HrGradeLevelMapper, HrGradeLevel> {
}
