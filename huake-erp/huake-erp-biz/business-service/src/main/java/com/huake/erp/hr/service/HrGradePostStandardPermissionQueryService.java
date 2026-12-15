package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrGradePostStandardMapper;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.vo.req.HrGradePostStandardReqVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;

/**
 * 岗位职级标准查询服务类
 *
 * @author heyangyang
 * @since 2026-07-31
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.POSITION_RANK_STANDARDS)
@Service
public class HrGradePostStandardPermissionQueryService extends AbstractOrderQueryService<HrGradePostStandardMapper, HrGradePostStandard>
        implements IPanoramaService {

    @Resource
    private HrGradePostStandardService hrGradePostStandardService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        HrGradePostStandardReqVo reqVo = new HrGradePostStandardReqVo();
        hrGradePostStandardService.buildPageReq(reqVo);
        reqVo.setIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(reqVo);
    }
}
