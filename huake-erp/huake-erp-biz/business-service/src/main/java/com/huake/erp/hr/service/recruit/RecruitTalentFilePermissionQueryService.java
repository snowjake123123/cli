package com.huake.erp.hr.service.recruit;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.RecruitTalentFileMapper;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 人才档案查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.TALENT_FILE_MANAGE)
@Service
public class RecruitTalentFilePermissionQueryService extends AbstractOrderQueryService<RecruitTalentFileMapper, RecruitTalentFile>
        implements IPanoramaService {
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
