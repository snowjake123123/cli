package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoConferenceTemplateVisibleMapper;
import com.huake.erp.co.entity.CoConferenceTemplateVisible;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 会议参会人关联表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoConferenceTemplateVisibleService extends ServiceImpl<CoConferenceTemplateVisibleMapper, CoConferenceTemplateVisible> {

    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService sysDeptService;

    @Resource
    private SysPostService postService;

    /**
     * 查询模板可见人列表
     *
     * @param templateIds 模板id列表
     * @return {@link List }<{@link CoConferenceTemplateVisible }>
     */
    public List<CoConferenceTemplateVisible> selectListByTemplateIds(List<Long> templateIds, Long orgId) {
        return baseMapper.selectListByTemplateIds(templateIds, orgId);
    }

    /**
     * 保存模板可见人员信息
     *
     * @param visibles   模板可见范围对象
     * @param templateId 模板id
     * @param user       用户信息
     */
    public void saveVisibles(List<CoConferenceTemplateVisible> visibles, Long templateId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(visibles)) {
            return;
        }
        // 查询用户
        Set<Long> userIds = visibles.stream().filter(visible -> visible.getDeptOrUsrType() == 0).map(CoConferenceTemplateVisible::getDeptOrUsrId).collect(Collectors.toSet());
        Map<Long, String> userIdNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(userIds)) {
            userIdNameMap = sysUserQueryService.getUserIdNameMapByUserIds(Lists.newArrayList(userIds));
        }
        // 查询部门
        Set<Long> deptIds = visibles.stream().filter(visible -> visible.getDeptOrUsrType() == 2).map(CoConferenceTemplateVisible::getDeptOrUsrId).collect(Collectors.toSet());
        Map<Long, String> deptIdNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(userIds)) {
            List<SysDept> sysDepts = sysDeptService.getDeptByUserIds(user.getOrgId(), Lists.newArrayList(deptIds));
            deptIdNameMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName));
        }
        // 查询岗位
        Set<Long> postIds = visibles.stream().filter(visible -> visible.getDeptOrUsrType() == 1).map(CoConferenceTemplateVisible::getDeptOrUsrId).collect(Collectors.toSet());
        Map<Long, String> postIdNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(userIds)) {
            List<SysPost> postByUserIds = postService.getPostByUserIds(Lists.newArrayList(postIds));
            postIdNameMap = postByUserIds.stream().collect(Collectors.toMap(SysPost::getPostId, SysPost::getPostName));
        }
        // 保存关联参会人信息
        for (CoConferenceTemplateVisible visible : visibles) {
            visible.setId(IdWorker.getId());
            visible.setTemplateId(templateId);
            visible.setOrgId(user.getOrgId());
            visible.setTenantId(user.getTenantId());
            if (visible.getDeptOrUsrType() == 0) {
                visible.setDeptOrUsrName(userIdNameMap.getOrDefault(visible.getDeptOrUsrId(), null));
            }
            if (visible.getDeptOrUsrType() == 1) {
                visible.setDeptOrUsrName(postIdNameMap.getOrDefault(visible.getDeptOrUsrId(), null));
            }
            if (visible.getDeptOrUsrType() == 2) {
                visible.setDeptOrUsrName(deptIdNameMap.getOrDefault(visible.getDeptOrUsrId(), null));
            }
        }
        baseMapper.saveBatchSql(visibles);
    }

    public void deleteByTemplateIds(List<Long> templateIds, Long orgId) {
        baseMapper.deleteByTemplateIds(templateIds, orgId);
    }
}
