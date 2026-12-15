package com.huake.erp.co.service;

import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoDocumentMapper;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.vo.req.CoDocumentPageSelVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 我的文档查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.COLLABORATIVE_OFFICE_DOCUMENTS)
@Service
public class CoDocumentPermissionQueryService extends AbstractOrderQueryService<CoDocumentMapper, CoDocument>
        implements IPanoramaService {

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {

        CoDocumentPageSelVo pageSelVo = new CoDocumentPageSelVo();
        pageSelVo.setOrgId(permissionVo.getOrgId());
        // 获取子分类信息
        pageSelVo.setCreateByList(Lists.newArrayList(permissionVo.getUserId()));
        // 设置id信息
        pageSelVo.setDocumentIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(pageSelVo);
    }
}
