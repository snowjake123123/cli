package com.huake.erp.business.service.inq;

import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 销售询价表 服务实现类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Service
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.INQ_SALE_INQUIRY)
public class InqSaleInquiryPermissionQueryService extends AbstractOrderQueryService<InqSaleInquiryMapper, InqSaleInquiry>
        implements IPanoramaService {
    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;

    /**
     * 优先级判断是否走默认逻辑判断
     *
     * @return 是否走全部判断逻辑
     */
    @Override
    public boolean enableAllPermissionFirst() {
        return false;
    }
    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> permissionUserIds = new ArrayList<>();
        if (!user.isOrgGeneralManager()) {
            Set<Long> userIdsPermission = sysUserAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
            permissionUserIds.add(user.getUserId());
            permissionUserIds.addAll(userIdsPermission);
            permissionVo.setUserIdsPermission(permissionUserIds);
        } else {
            permissionVo.setUserIdsPermission(null);
        }
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
