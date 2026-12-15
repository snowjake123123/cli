package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrGradeArchiveMapper;
import com.huake.erp.hr.entity.HrGradeArchive;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 职级档案 查询服务类
 *
 * @author heyangyang
 * @since 2026-07-31
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.RANK_FILES)
@Service
public class HrGradeArchivePermissionQueryService extends AbstractOrderQueryService<HrGradeArchiveMapper, HrGradeArchive>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
