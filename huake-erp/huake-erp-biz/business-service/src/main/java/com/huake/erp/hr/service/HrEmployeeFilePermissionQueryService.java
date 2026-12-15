package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

/**
 * 员工档案查询服务类
 *
 * @author heyangyang
 * @since 2026-07-29
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EMPLOYEE_FILE)
@Service
public class HrEmployeeFilePermissionQueryService extends AbstractOrderQueryService<HrEmployeeFileMapper, HrEmployeeFileBase> {

}
