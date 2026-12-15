package com.huake.erp.co.service.report.engine;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.dao.report.CoWrRuleScopeMapper;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleScope;
import com.huake.erp.co.enums.report.ScopeTypeEnum;
import com.huake.erp.co.vo.req.report.CoWrRuleSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysUserDeptMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.dao.SysUserPostMapper;
import com.huake.erp.user.dao.SysUserRoleMapper;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.vo.resp.SysUserAndDeptStrVo;
import com.huake.erp.user.vo.resp.SysUserPostVo;
import com.huake.erp.user.vo.resp.SysUserRoleVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作报告中心-规则命中引擎
 * <p>
 * 负责规则命中判定、命中人员解析与规则冲突检测；成员查询基于部门/岗位/角色/人员四类并集并过滤在职用户。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Component
public class RuleMatchEngine {

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private CoWrRuleScopeMapper coWrRuleScopeMapper;

    @Resource
    private SysUserDeptMapper sysUserDeptMapper;

    @Resource
    private SysUserPostMapper sysUserPostMapper;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 命中判定：返回汇报人当前应遵循的启用规则
     * <p>
     * 命中条件为汇报人落在「适用部门 ∪ 岗位 ∪ 角色 成员 ∪ 指定人员」中；多条命中取更新时间最新，并列取规则ID最大。
     *
     * @param reporterId 汇报人ID
     * @param reportType 报告类型
     * @return 命中规则，未命中返回 null
     */
    public CoWrRule match(Long reporterId, Integer reportType) {
        if (JHLongUtil.isNullOrZero(reporterId)) {
            return null;
        }
        Long orgId = currentOrgId();
        if (JHLongUtil.isNullOrZero(orgId)) {
            return null;
        }
        List<CoWrRule> rules = coWrRuleMapper.selectEnabledRule(orgId, reportType);
        if (CollUtil.isEmpty(rules)) {
            return null;
        }
        CoWrRule hitRule = null;
        for (CoWrRule rule : rules) {
            if (isHit(rule, reporterId, orgId)) {
                hitRule = latest(hitRule, rule);
            }
        }
        return hitRule;
    }

    /**
     * 按规则解析命中人员
     *
     * @param rule 规则
     * @return 命中人员列表
     */
    public List<CoWrRuleMemberRespVo> hitMembers(CoWrRule rule) {
        if (rule == null || JHLongUtil.isNullOrZero(rule.getRuleId())) {
            return Collections.emptyList();
        }
        List<CoWrRuleScope> scopes = coWrRuleScopeMapper.selectByRuleId(rule.getRuleId());
        return hitMembers(convertScopes(scopes), rule.getOrgId());
    }

    /**
     * 按适用范围明细解析命中人员（四类并集去重 + 在职过滤）
     *
     * @param scopeList 适用范围明细
     * @param orgId     组织ID
     * @return 命中人员列表
     */
    public List<CoWrRuleMemberRespVo> hitMembers(List<CoWrRuleScopeVo> scopeList, Long orgId) {
        if (CollUtil.isEmpty(scopeList)) {
            return Collections.emptyList();
        }
        List<Long> deptIds = new ArrayList<>();
        List<Long> postIds = new ArrayList<>();
        List<Long> roleIds = new ArrayList<>();
        List<Long> userIds = new ArrayList<>();
        for (CoWrRuleScopeVo scope : scopeList) {
            ScopeTypeEnum scopeType = ScopeTypeEnum.of(scope.getScopeType());
            if (scopeType == null || JHLongUtil.isNullOrZero(scope.getTargetId())) {
                continue;
            }
            switch (scopeType) {
                case DEPT -> deptIds.add(scope.getTargetId());
                case POST -> postIds.add(scope.getTargetId());
                case ROLE -> roleIds.add(scope.getTargetId());
                case USER -> userIds.add(scope.getTargetId());
                default -> {
                    // 未知范围类型忽略
                }
            }
        }
        Map<Long, SysUser> userMap = new LinkedHashMap<>();
        if (CollUtil.isNotEmpty(deptIds)) {
            collectInWorkUsers(userMap, sysUserDeptMapper.getUsersByDeptIds(deptIds));
        }
        if (CollUtil.isNotEmpty(postIds)) {
            collectInWorkUsers(userMap, sysUserPostMapper.getUsersByPostIds(postIds));
        }
        if (CollUtil.isNotEmpty(roleIds)) {
            collectInWorkUsers(userMap, sysUserRoleMapper.getUsersByRoleIds(roleIds));
        }
        if (CollUtil.isNotEmpty(userIds)) {
            collectInWorkUsers(userMap, sysUserMapper.getUserByIds(userIds));
        }
        if (userMap.isEmpty()) {
            return Collections.emptyList();
        }
        return buildMembers(userMap, orgId);
    }

    /**
     * 冲突检测：与同组织同报告类型的其它启用规则比对部门/岗位/角色是否重叠
     *
     * @param reqVo 待校验规则
     * @return 冲突文案（多个以「；」分隔），无冲突返回 null
     */
    public String conflictCheck(CoWrRuleSaveReqVo reqVo) {
        if (reqVo == null || reqVo.getReportType() == null) {
            return null;
        }
        Long orgId = currentOrgId();
        if (JHLongUtil.isNullOrZero(orgId)) {
            return null;
        }
        Set<String> newKeys = buildScopeKeys(reqVo.getScopeList());
        if (newKeys.isEmpty()) {
            return null;
        }
        List<CoWrRule> rules = coWrRuleMapper.selectEnabledRule(orgId, reqVo.getReportType());
        if (CollUtil.isEmpty(rules)) {
            return null;
        }
        List<String> messages = new ArrayList<>();
        for (CoWrRule rule : rules) {
            if (Objects.equals(rule.getRuleId(), reqVo.getRuleId())) {
                continue;
            }
            List<CoWrRuleScope> scopes = coWrRuleScopeMapper.selectByRuleId(rule.getRuleId());
            Set<String> overlapNames = new LinkedHashSet<>();
            for (CoWrRuleScope scope : scopes) {
                if (!isDeptPostRole(scope.getScopeType())) {
                    continue;
                }
                String key = scope.getScopeType() + ":" + scope.getTargetId();
                if (newKeys.contains(key)) {
                    overlapNames.add(scope.getTargetName());
                }
            }
            if (CollUtil.isNotEmpty(overlapNames)) {
                messages.add(String.join("、", overlapNames) + "，已命中规则【" + rule.getRuleName() + "】！");
            }
        }
        return messages.isEmpty() ? null : String.join("；", messages);
    }

    /**
     * 规则名称重复校验
     *
     * @param orgId         组织ID
     * @param reportType    报告类型
     * @param ruleName      规则名称
     * @param excludeRuleId 排除的规则ID
     * @return true-已存在重名
     */
    public boolean ruleNameExists(Long orgId, Integer reportType, String ruleName, Long excludeRuleId) {
        if (JHLongUtil.isNullOrZero(orgId) || reportType == null || CharSequenceUtil.isBlank(ruleName)) {
            return false;
        }
        Long count = coWrRuleMapper.countByRuleName(orgId, reportType, ruleName, excludeRuleId);
        return count != null && count > 0;
    }

    /**
     * 判断汇报人是否命中指定规则
     *
     * @param rule       规则
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return true-命中
     */
    private boolean isHit(CoWrRule rule, Long reporterId, Long orgId) {
        List<CoWrRuleScope> scopes = coWrRuleScopeMapper.selectByRuleId(rule.getRuleId());
        List<CoWrRuleMemberRespVo> members = hitMembers(convertScopes(scopes), orgId);
        return members.stream().anyMatch(member -> Objects.equals(member.getUserId(), reporterId));
    }

    /**
     * 经营范围实体转为请求 VO（供命中解析复用）
     *
     * @param scopes 范围实体集合
     * @return 范围请求 VO 集合
     */
    private List<CoWrRuleScopeVo> convertScopes(List<CoWrRuleScope> scopes) {
        if (CollUtil.isEmpty(scopes)) {
            return Collections.emptyList();
        }
        return scopes.stream().map(scope -> {
            CoWrRuleScopeVo scopeVo = new CoWrRuleScopeVo();
            scopeVo.setScopeType(scope.getScopeType());
            scopeVo.setTargetId(scope.getTargetId());
            scopeVo.setTargetName(scope.getTargetName());
            return scopeVo;
        }).collect(Collectors.toList());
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

    /**
     * 组装命中人员展示数据（补充部门/岗位/角色名称）
     *
     * @param userMap 用户 Map
     * @param orgId   组织ID
     * @return 命中人员列表
     */
    private List<CoWrRuleMemberRespVo> buildMembers(Map<Long, SysUser> userMap, Long orgId) {
        Set<Long> userIds = userMap.keySet();
        Map<Long, String> deptNameMap = new HashMap<>();
        if (JHLongUtil.isNotNullOrZero(orgId)) {
            List<SysUserAndDeptStrVo> deptInfos = sysUserDeptMapper.getUserDeptInfos(orgId, userIds);
            if (CollUtil.isNotEmpty(deptInfos)) {
                for (SysUserAndDeptStrVo deptInfo : deptInfos) {
                    deptNameMap.put(deptInfo.getUserId(), deptInfo.getDeptName());
                }
            }
        }
        Map<Long, Long> deptIdMap = new HashMap<>();
        List<SysUserDept> relations = sysUserDeptMapper.selectList(
                new LambdaQueryWrapper<SysUserDept>().in(SysUserDept::getUserId, userIds));
        if (CollUtil.isNotEmpty(relations)) {
            for (SysUserDept relation : relations) {
                deptIdMap.putIfAbsent(relation.getUserId(), relation.getDeptId());
            }
        }
        Map<Long, String> postNameMap = new HashMap<>();
        List<SysUserPostVo> userPostVos = sysUserPostMapper.getUserPostByUserIds(userIds);
        if (CollUtil.isNotEmpty(userPostVos)) {
            for (SysUserPostVo userPostVo : userPostVos) {
                postNameMap.put(userPostVo.getUserId(), joinPostNames(userPostVo.getPost()));
            }
        }
        Map<Long, String> roleNameMap = new HashMap<>();
        List<SysUserRoleVo> userRoleVos = sysUserRoleMapper.getUserRoleByUserIds(userIds);
        if (CollUtil.isNotEmpty(userRoleVos)) {
            for (SysUserRoleVo userRoleVo : userRoleVos) {
                roleNameMap.put(userRoleVo.getUserId(), joinRoleNames(userRoleVo.getRole()));
            }
        }
        List<CoWrRuleMemberRespVo> members = new ArrayList<>(userMap.size());
        for (SysUser user : userMap.values()) {
            CoWrRuleMemberRespVo member = new CoWrRuleMemberRespVo();
            member.setUserId(user.getUserId());
            member.setUserName(user.getRealName());
            member.setDeptId(deptIdMap.get(user.getUserId()));
            member.setDeptName(deptNameMap.get(user.getUserId()));
            member.setPostName(postNameMap.get(user.getUserId()));
            member.setRoleName(roleNameMap.get(user.getUserId()));
            members.add(member);
        }
        return members;
    }

    /**
     * 拼接岗位名称
     *
     * @param posts 岗位集合
     * @return 岗位名称（逗号分隔）
     */
    private String joinPostNames(List<SysPost> posts) {
        if (CollUtil.isEmpty(posts)) {
            return null;
        }
        return posts.stream().map(SysPost::getPostName).filter(Objects::nonNull).collect(Collectors.joining(","));
    }

    /**
     * 拼接角色名称
     *
     * @param roles 角色集合
     * @return 角色名称（逗号分隔）
     */
    private String joinRoleNames(List<SysRole> roles) {
        if (CollUtil.isEmpty(roles)) {
            return null;
        }
        return roles.stream().map(SysRole::getRoleName).filter(Objects::nonNull).collect(Collectors.joining(","));
    }

    /**
     * 构建部门/岗位/角色范围键集合（适用人员不参与冲突判定）
     *
     * @param scopeList 适用范围明细
     * @return 范围键集合（type:id）
     */
    private Set<String> buildScopeKeys(List<CoWrRuleScopeVo> scopeList) {
        if (CollUtil.isEmpty(scopeList)) {
            return Collections.emptySet();
        }
        Set<String> keys = new HashSet<>();
        for (CoWrRuleScopeVo scope : scopeList) {
            if (!isDeptPostRole(scope.getScopeType()) || JHLongUtil.isNullOrZero(scope.getTargetId())) {
                continue;
            }
            keys.add(scope.getScopeType() + ":" + scope.getTargetId());
        }
        return keys;
    }

    /**
     * 判断是否为部门/岗位/角色范围类型
     *
     * @param scopeType 范围类型
     * @return true-部门/岗位/角色
     */
    private boolean isDeptPostRole(Integer scopeType) {
        return Objects.equals(scopeType, ScopeTypeEnum.DEPT.getCode())
                || Objects.equals(scopeType, ScopeTypeEnum.POST.getCode())
                || Objects.equals(scopeType, ScopeTypeEnum.ROLE.getCode());
    }

    /**
     * 取更新时间最新（并列取规则ID最大）的规则
     *
     * @param current   当前最优
     * @param candidate 待比较
     * @return 更优规则
     */
    private CoWrRule latest(CoWrRule current, CoWrRule candidate) {
        if (current == null) {
            return candidate;
        }
        Date currentTime = current.getUpdateTime();
        Date candidateTime = candidate.getUpdateTime();
        if (currentTime == null && candidateTime == null) {
            return candidate.getRuleId() > current.getRuleId() ? candidate : current;
        }
        if (currentTime == null) {
            return candidate;
        }
        if (candidateTime == null) {
            return current;
        }
        int compare = candidateTime.compareTo(currentTime);
        if (compare > 0) {
            return candidate;
        }
        if (compare == 0) {
            return candidate.getRuleId() > current.getRuleId() ? candidate : current;
        }
        return current;
    }

    /**
     * 获取当前登录用户组织ID
     *
     * @return 组织ID
     */
    private Long currentOrgId() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return simpleUser == null ? null : simpleUser.getOrgId();
    }
}
