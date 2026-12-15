package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.user.dao.SysUserDeptMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.vo.resp.SysDeptUserVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户部门关联表 服务类
 *
 * @author xiaokang
 * @since 2023-12-13
 */
@Slf4j
@Service
public class SysUserDeptService extends ServiceImpl<SysUserDeptMapper, SysUserDept> {

    /**
     * 根据用户ID集合获取部门列表
     *
     * @param userIds 用户ID集合
     * @return 部门列表
     */
    public Set<SysDept> getDeptByUserIds(Set<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Sets.newHashSet();
        }
        return baseMapper.getDeptByUserIds(userIds);
    }


    /**
     * 查询部门下所有用户ids
     *
     * @param deptIds 部门ids
     * @return 用户ids
     */
    public Set<Long> getUserDeptByDeptIds(Set<Long> deptIds) {
        return baseMapper.getUserIdsByDeptIds(deptIds);
    }


    public List<SysDeptUserVo> getUserDeptByUserIds(Long orgId, Set<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return CollUtil.newArrayList();
        }
        return baseMapper.getUserDeptByUserIds(orgId, userIds);
    }

    public void batchInsertUserDept(Long userId, List<Long> deptIds, Long tenantId) {
        if (CollUtil.isEmpty(deptIds)) {
            return;
        }
        List<SysUserDept> sysUserDepts = deptIds.stream().map(deptId -> {
            SysUserDept sysUserDept = new SysUserDept();
            sysUserDept.setUserId(userId);
            sysUserDept.setDeptId(deptId);
            sysUserDept.setTenantId(tenantId);
            return sysUserDept;
        }).collect(Collectors.toList());
        baseMapper.batchInsertUserDept(sysUserDepts);
    }
}

