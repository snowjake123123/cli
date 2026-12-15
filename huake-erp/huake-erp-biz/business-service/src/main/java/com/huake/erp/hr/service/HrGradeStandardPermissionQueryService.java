package com.huake.erp.hr.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.HrGradeStandardMapper;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.vo.req.HrGradeStandardReqVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;

/**
 * 通用职级标准查询服务类
 *
 * @author heyangyang
 * @since 2026-07-31
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.GENERAL_RANK_STANDARDS)
@Service
public class HrGradeStandardPermissionQueryService extends AbstractOrderQueryService<HrGradeStandardMapper, HrGradeStandard>
        implements IPanoramaService {

    @Resource
    private HrGradeStandardService hrGradeStandardService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        HrGradeStandardReqVo reqVo = new HrGradeStandardReqVo();
        hrGradeStandardService.buildPageReq(reqVo);
        reqVo.setIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(reqVo);
    }
}
