package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizChatMemberMapper;
import com.huake.erp.business.entity.BizChatMember;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 聊天组群成员表(BizChatMember)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-25
 */
@Service
public class BizChatMemberService extends ServiceImpl<BizChatMemberMapper, BizChatMember> {


    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 校验成员是否在该群内
     *
     * @param groupId 群组id
     * @param userId  群员id
     * @return boolean
     */
    public Boolean checkMemberInGroup(Long groupId, Long userId) {
        LambdaQueryWrapper<BizChatMember> lwq = new LambdaQueryWrapper<>();
        lwq.eq(BizChatMember::getGroupId, groupId);
        lwq.eq(BizChatMember::getUserId, userId);
        lwq.eq(BizChatMember::getIsRemove, false);
        return baseMapper.selectCount(lwq) > 0;
    }


    /**
     * 查询群组成员
     *
     * @param groupId 群组id
     * @return userId
     */
    public List<Long> getGroupMemberUserIds(Long groupId) {
        LambdaQueryWrapper<BizChatMember> lwq = new LambdaQueryWrapper<>();
        lwq.eq(BizChatMember::getGroupId, groupId);
        lwq.eq(BizChatMember::getIsRemove, false);
        List<BizChatMember> chatMembers = baseMapper.selectList(lwq);
        return Lists.newArrayList(chatMembers.stream().map(BizChatMember::getUserId).toList());
    }


    /**
     * 查询群组成员
     *
     * @param groupId 群组id
     * @return #{@link BizChatMemberVo}
     */
    public List<BizChatMemberVo> getGroupMemberByGroupId(Long groupId) {
        LambdaQueryWrapper<BizChatMember> lwq = new LambdaQueryWrapper<>();
        lwq.eq(BizChatMember::getGroupId, groupId);
        lwq.eq(BizChatMember::getIsRemove, false);
        List<BizChatMember> bizChatMembers = baseMapper.selectList(lwq);
        List<BizChatMemberVo> memberVos = BeanUtil.copyToList(bizChatMembers, BizChatMemberVo.class);
        if (CollUtil.isEmpty(memberVos)) {
            return Lists.newArrayList();
        }

        Set<Long> userIds = memberVos.stream().map(BizChatMemberVo::getUserId).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(Lists.newArrayList(userIds));
        memberVos.forEach(member -> {
            // 消息发送者头像等字段
            Long userId = member.getUserId();
            if (userMap.containsKey(userId)) {
                SysUser sysUser = userMap.get(userId);
                member.setUserName(sysUser.getRealName());
                member.setUserEnName(sysUser.getUserEnName());
            }
        });
        return memberVos.stream()
                .collect(Collectors.toMap(BizChatMemberVo::getUserId,
                        member -> member, (k1, k2) -> k1))
                .values().stream().toList();
    }

    /**
     * 查询群组内未删除的不包含自己的群员
     *
     * @param groupId 聊天群组id
     * @return #{@link BizChatMemberVo}
     */
    public BaseResult<List<BizChatMemberVo>> getExcludingSelfMembers(Long groupId) {
        List<BizChatMemberVo> chatMemberVos = this.getGroupMemberByGroupId(groupId);
        List<BizChatMemberVo> memberVos = Lists.newArrayList();
        if (CollUtil.isNotEmpty(chatMemberVos)) {
            // 排除掉自己
            Long userId = SecurityUtil.getUser().getUserId();
            memberVos = chatMemberVos.stream().filter(v -> Objects.nonNull(v.getUserId()) && !v.getUserId().equals(userId)).toList();
        }
        return BaseResult.ofSuccess(memberVos);
    }

    public BaseResult<List<BizChatMemberVo>> getIncludedSelfMembers(Long groupId) {
        List<BizChatMemberVo> chatMemberVos = this.getGroupMemberByGroupId(groupId);
        return BaseResult.ofSuccess(chatMemberVos);
    }
}

