package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.co.dao.CoPublicDocumentMapper;
import com.huake.erp.co.entity.CoPublicDocCategoryRelated;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.vo.req.CoPublicDocumentReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 公共文档查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PUBLIC_DOCUMENT)
@Service
public class CoPublicDocumentPermissionQueryService extends AbstractOrderQueryService<CoPublicDocumentMapper, CoPublicDocument>
        implements IPanoramaService {

    @Resource
    private DocCategoryAuthorizeService authorizeService;

    @Resource
    private CoPublicDocCategoryRelatedService categoryRelatedService;

    /**
     * 全景图权限校验(根据page分页接口重新获取数据)
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoPublicDocumentReqVo pageSelVo = new CoPublicDocumentReqVo();
        pageSelVo.setOrgId(user.getOrgId());
        pageSelVo.setCategoryIds(authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY));

        List<CoPublicDocCategoryRelated> allDoc = categoryRelatedService.list(new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                .in(CollUtil.isNotEmpty(pageSelVo.getCategoryIds()), CoPublicDocCategoryRelated::getCategoryId, pageSelVo.getCategoryIds()));
        if (CollUtil.isEmpty(allDoc) || allDoc.stream().noneMatch(doc -> Objects.equals(doc.getDocumentId(), permissionVo.getOrderId()))) {
            return false;
        }

        List<Long> userAuthIds = baseMapper.selectAuthDocIds(user.getOrgId(), user.getUserId(), pageSelVo.getCategoryIds());
        if ((CollUtil.isEmpty(userAuthIds) && !user.isOrgGeneralManager())) {
            return false;
        }
        pageSelVo.setDocIds(userAuthIds);
        if (user.isOrgGeneralManager()) {
            pageSelVo.setDocIds(Collections.singletonList(permissionVo.getOrderId()));
        }

        return baseMapper.isPanoramaPermission(pageSelVo);
    }
}
