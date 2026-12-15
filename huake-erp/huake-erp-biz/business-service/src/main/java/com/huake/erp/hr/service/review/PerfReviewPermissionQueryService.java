package com.huake.erp.hr.service.review;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.PerfReviewMapper;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseReqVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;

/**
 * 绩效复审查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PERF_REVIEW)
@Service
public class PerfReviewPermissionQueryService extends AbstractOrderQueryService<PerfReviewMapper, PerfReviewBase>
        implements IPanoramaService {

    @Resource
    private PerfReviewService perfReviewService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        PerfReviewBaseReqVo reqVo = new PerfReviewBaseReqVo();
        perfReviewService.checkPermissionAndSetDefaultValue(reqVo);
        reqVo.setIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(reqVo);
    }
}
