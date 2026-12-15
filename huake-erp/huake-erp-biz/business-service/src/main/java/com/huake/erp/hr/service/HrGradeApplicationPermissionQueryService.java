package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrGradeApplicationMapper;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 职级申请查询服务类
 *
 * @author heyangyang
 * @since 2026-07-31
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.RANK_APPLICATION)
@Service
public class HrGradeApplicationPermissionQueryService extends AbstractOrderQueryService<HrGradeApplicationMapper, HrGradeApplication>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
