package com.huake.erp.co.service.report.engine;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.co.dao.report.CoWrRuleChainMapper;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import com.huake.erp.co.enums.report.ReceiveTypeEnum;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.dao.SysUserPostMapper;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysUserPostVo;
import com.huake.erp.workflow.util.ProcessUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工作报告中心-汇报链解析器
 * <p>
 * 一级/二级/N级主管复用 {@link ProcessUtil} 的直属主管能力（仅支持 1~5 级），
 * 指定岗位取岗位成员，指定人员直接取人；是否负责审阅由调用方依据 chain.reviewFlag 判定。
 * 局限：当汇报人在组织内未配置直属主管时该节点解析为空。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Component
public class ChainResolver {

    /**
     * ProcessUtil 支持的主管层级上限
     */
    private static final int MAX_LEADER_LEVEL = 5;

    @Resource
    private CoWrRuleChainMapper coWrRuleChainMapper;

    @Resource
    private SysUserPostMapper sysUserPostMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 判断汇报链是否可解析（存在至少一个接收人）
     *
     * @param rule       规则
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return true-可解析
     */
    public boolean resolvable(CoWrRule rule, Long reporterId, Long orgId) {
        return CollUtil.isNotEmpty(resolve(rule, reporterId, orgId));
    }

    /**
     * 解析汇报链接收人
     *
     * @param rule       规则
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return 接收人列表（去重，仅返回用户ID与姓名）
     */
    public List<CoWrRuleMemberRespVo> resolve(CoWrRule rule, Long reporterId, Long orgId) {
        if (rule == null || JHLongUtil.isNullOrZero(rule.getRuleId())
                || JHLongUtil.isNullOrZero(reporterId) || JHLongUtil.isNullOrZero(orgId)) {
            return Collections.emptyList();
        }
        List<CoWrRuleChain> chains = coWrRuleChainMapper.selectByRuleId(rule.getRuleId());
        if (CollUtil.isEmpty(chains)) {
            return Collections.emptyList();
        }
        Map<Long, SysUser> userMap = new LinkedHashMap<>();
        for (CoWrRuleChain chain : chains) {
            collectChain(userMap, chain, reporterId, orgId);
        }
        return toMembers(userMap);
    }

    /**
     * 解析单个汇报链节点的接收人（供报告提交时按节点判定是否负责审阅）
     *
     * @param chain      汇报链节点
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return 接收人列表（去重，仅返回用户ID与姓名）
     */
    public List<CoWrRuleMemberRespVo> resolveNode(CoWrRuleChain chain, Long reporterId, Long orgId) {
        if (chain == null || JHLongUtil.isNullOrZero(reporterId) || JHLongUtil.isNullOrZero(orgId)) {
            return Collections.emptyList();
        }
        Map<Long, SysUser> userMap = new LinkedHashMap<>();
        collectChain(userMap, chain, reporterId, orgId);
        return toMembers(userMap);
    }

    /**
     * 收集单个汇报链节点的在职接收人
     *
     * @param userMap    结果 Map
     * @param chain      汇报链节点
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     */
    private void collectChain(Map<Long, SysUser> userMap, CoWrRuleChain chain, Long reporterId, Long orgId) {
        ReceiveTypeEnum receiveType = ReceiveTypeEnum.of(chain.getReceiveType());
        if (receiveType == null) {
            return;
        }
        switch (receiveType) {
            case FIRST_LEADER -> collectLeader(userMap, reporterId, orgId, 1);
            case SECOND_LEADER -> collectLeader(userMap, reporterId, orgId, 2);
            case NTH_LEADER -> collectLeader(userMap, reporterId, orgId, chain.getLevelN());
            case DESIGNATED_POST -> {
                if (JHLongUtil.isNotNullOrZero(chain.getTargetId())) {
                    collectInWorkUsers(userMap, sysUserPostMapper.getUsersByPostIds(
                            new ArrayList<>(List.of(chain.getTargetId()))));
                }
            }
            case DESIGNATED_USER -> {
                if (JHLongUtil.isNotNullOrZero(chain.getTargetId())) {
                    collectInWorkUsers(userMap, sysUserMapper.getUserByIds(
                            new ArrayList<>(List.of(chain.getTargetId()))));
                }
            }
            default -> {
                // 未支持的接收方式忽略
            }
        }
    }

    /**
     * Map 转成员展示数据
     *
     * @param userMap 用户 Map
     * @return 成员列表
     */
    private List<CoWrRuleMemberRespVo> toMembers(Map<Long, SysUser> userMap) {
        if (userMap.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, String> postNameMap = new HashMap<>();
        List<SysUserPostVo> userPostVos = sysUserPostMapper.getUserPostByUserIds(userMap.keySet());
        if (CollUtil.isNotEmpty(userPostVos)) {
            for (SysUserPostVo userPostVo : userPostVos) {
                postNameMap.put(userPostVo.getUserId(), joinPostNames(userPostVo.getPost()));
            }
        }
        List<CoWrRuleMemberRespVo> members = new ArrayList<>(userMap.size());
        for (SysUser user : userMap.values()) {
            CoWrRuleMemberRespVo member = new CoWrRuleMemberRespVo();
            member.setUserId(user.getUserId());
            member.setUserName(user.getRealName());
            member.setPostName(postNameMap.get(user.getUserId()));
            members.add(member);
        }
        return members;
    }

    /**
     * 拼接岗位名称
     *
     * @param posts 岗位集合
     * @return 岗位名称（逗号分隔），无岗位返回 null
     */
    private String joinPostNames(List<SysPost> posts) {
        if (CollUtil.isEmpty(posts)) {
            return null;
        }
        String names = posts.stream().map(SysPost::getPostName).filter(Objects::nonNull)
                .collect(Collectors.joining(","));
        return CharSequenceUtil.isBlank(names) ? null : names;
    }

    /**
     * 解析指定层级直属主管并收集
     *
     * @param userMap    结果 Map
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @param level      层级
     */
    private void collectLeader(Map<Long, SysUser> userMap, Long reporterId, Long orgId, Integer level) {
        if (level == null || level < 1 || level > MAX_LEADER_LEVEL) {
            log.warn("汇报链主管层级超出支持范围，忽略该节点，level={}", level);
            return;
        }
        try {
            SysUser startUser = new SysUser();
            startUser.setUserId(reporterId);
            Long leaderId = ProcessUtil.getDeptLeader(startUser, orgId, level);
            if (JHLongUtil.isNullOrZero(leaderId)) {
                return;
            }
            collectInWorkUsers(userMap, sysUserMapper.getUserByIds(new ArrayList<>(List.of(leaderId))));
        } catch (Exception ex) {
            log.warn("汇报链主管解析失败，reporterId={}, orgId={}, level={}", reporterId, orgId, level, ex);
        }
    }

    /**
     * 收集在职用户（user_status=0）到有序 Map
     *
     * @param userMap 结果 Map
     * @param users   用户集合
     */
    private void collectInWorkUsers(Map<Long, SysUser> userMap, List<SysUser> users) {
        if (CollUtil.isEmpty(users)) {
            return;
        }
        for (SysUser user : users) {
            if (user == null || JHLongUtil.isNullOrZero(user.getUserId())) {
                continue;
            }
            if (Objects.equals(user.getUserStatus(), 0)) {
                userMap.putIfAbsent(user.getUserId(), user);
            }
        }
    }
}
