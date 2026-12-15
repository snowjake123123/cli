package com.huake.erp.hr.service.recruit;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.hr.dao.RecruitOfferLetterMapper;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 录取通知查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.OFFER_LETTER)
@Service
public class RecruitOfferLetterPermissionQueryService extends AbstractOrderQueryService<RecruitOfferLetterMapper, RecruitOfferLetter>
        implements IPanoramaService {


    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
