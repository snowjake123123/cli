package com.huake.erp.hr.service.scheme;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfSchemeMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeReqVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeDeptPostVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 绩效方案查询服务类
 *
 * @author heyangyang
 * @since 2025-10-13
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.PERF_SCHEME)
@Service
public class PerfSchemePermissionQueryService extends AbstractOrderQueryService<PerfSchemeMapper, PerfSchemeBase>
        implements IPanoramaService {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysDeptService deptService;

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PerfSchemeReqVo reqVo = new PerfSchemeReqVo();
        reqVo.setOrgId(permissionVo.getOrgId());
        // 获取权限用户集合
        Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        authScopeUserIds.add(user.getUserId());
        // 获取权限用户部门岗位信息
        List<PerfSchemeDeptPostVo> deptAndPost = baseMapper.listDeptAndPostByUserIds(authScopeUserIds);
        reqVo.setDeptPostList(deptAndPost);
        // 获取当前所选部门向下穿透，获取部门下所有部门
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            List<DownListVo> allChildrenDepts = deptService.getAllChildrenDepts(reqVo.getDeptIds().get(0), SecurityUtil.getUser().getOrgId());
            reqVo.setDeptIds(allChildrenDepts.stream().map(DownListVo::getId).collect(Collectors.toList()));
        }
        reqVo.setAuthUserIds(authScopeUserIds);
        reqVo.setCurrentUserId(user.getUserId());
        reqVo.setIds(Collections.singletonList(permissionVo.getOrderId()));
        return baseMapper.isPanoramaPermission(reqVo);
    }
}
