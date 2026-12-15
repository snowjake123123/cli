package com.huake.erp.user.service;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.SysPageHeaderRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-18
 */
@Service
public class SysPageHeaderService {

    /**
     * 组织信息服务
     */
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 获取页眉数据
     *
     * @return 页眉数据
     */
    @Cacheable(cacheNames = {"org:header"}, unless = "#result == null")
    public SysPageHeaderRespVo getPageHeader() {
        // 查询缓存获取数据
        SecurityUserInfo user = SecurityUtil.getUser();
        SysOrganization organization = organizationService.getById(user.getOrgId());
        SysPageHeaderRespVo respVo = new SysPageHeaderRespVo();
        if (Objects.isNull(organization)) {
            return respVo;
        }
        buildPageHeaderResp(organization, respVo);
        return respVo;
    }

    /**
     * 构建页眉响应对象
     *
     * @param organization 组织信息
     * @param respVo       响应对象
     */
    private void buildPageHeaderResp(SysOrganization organization, SysPageHeaderRespVo respVo) {
        if (ObjectUtil.isNotNull(organization.getLogoRelatedId())) {
            SysFileRelated logo = fileRelatedSearchService.getFileRelatedById(organization.getLogoRelatedId());
            if (Objects.nonNull(logo)) {
                respVo.setLogoPath(logo.getFilePath());
            }
        }
        if (ObjectUtil.isNotNull(organization.getSystemTitle())) {
            respVo.setSystemTitle(organization.getSystemTitle());
        }
        if (Objects.nonNull(organization.getHeaderLogoRelatedId())) {
            SysFileRelated headerLogo = fileRelatedSearchService.getFileRelatedById(organization.getHeaderLogoRelatedId());
            if (Objects.nonNull(headerLogo)) {
                respVo.setHeaderLogoPath(headerLogo.getFilePath());
            }
        }
    }

}
