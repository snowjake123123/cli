package com.huake.erp.edm.clue.service;

import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.edm.clue.dao.BoClueBaseMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 线索查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.CLUE)
@Service
public class BoClueBasePermissionQueryService extends AbstractOrderQueryService<BoClueBaseMapper, BoClueBase>
        implements IPanoramaService {


    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        // 需要区我的线索 + 线索公海
        BoClueBasePageReqDto reqDto = new BoClueBasePageReqDto();
        reqDto.setOrgId(permissionVo.getOrgId());
        reqDto.setClueId(permissionVo.getOrderId());
        return baseMapper.isPanoramaPermission(reqDto);
    }
}
