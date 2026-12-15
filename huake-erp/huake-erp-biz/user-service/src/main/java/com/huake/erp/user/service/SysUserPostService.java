package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysUserPostMapper;
import com.huake.erp.user.entity.SysUserPost;
import com.huake.erp.user.vo.resp.SysUserPostVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户岗位关联表 服务类
 *
 * @author lwk
 * @since 2025-08-21
 */
@Slf4j
@Service
public class SysUserPostService extends ServiceImpl<SysUserPostMapper, SysUserPost> {

    public void batchInsertUserPost(Long userId, List<Long> postIds, Long tenantId) {
        if (CollUtil.isEmpty(postIds)) {
            return;
        }
        List<SysUserPost> sysUserPosts = postIds.stream().map(postId -> {
            SysUserPost sysUserDept = new SysUserPost();
            sysUserDept.setUserId(userId);
            sysUserDept.setPostId(postId);
            sysUserDept.setTenantId(tenantId);
            return sysUserDept;
        }).collect(Collectors.toList());
        baseMapper.batchInsertUserPost(sysUserPosts);
    }

    /**
     * 根据用户ID查询用户岗位关联信息
     *
     * @param userIds 用户ID集合
     * @return {@link List }<{@link SysUserPostVo }>
     */
    public List<SysUserPostVo> getUserPostByUserIds(Set<Long> userIds) {
        return baseMapper.getUserPostByUserIds(userIds);
    }
}

