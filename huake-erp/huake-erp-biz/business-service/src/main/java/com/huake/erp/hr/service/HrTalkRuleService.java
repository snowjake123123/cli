package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrTalkConfig;
import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.entity.HrTalkRuleScope;
import com.huake.erp.hr.entity.HrTalkTemplate;
import com.huake.erp.hr.enums.HrTalkEnableStatusEnum;
import com.huake.erp.hr.enums.HrTalkInterviewerTypeEnum;
import com.huake.erp.hr.enums.HrTalkPlanTimeTypeEnum;
import com.huake.erp.hr.enums.HrTalkRuleScopeTypeEnum;
import com.huake.erp.hr.enums.HrTalkSceneEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.dao.HrTalkConfigMapper;
import com.huake.erp.hr.dao.HrTalkRuleMapper;
import com.huake.erp.hr.dao.HrTalkRuleScopeMapper;
import com.huake.erp.hr.vo.req.HrTalkEnableReqVo;
import com.huake.erp.hr.vo.req.HrTalkRetentionSaveReqVo;
import com.huake.erp.hr.vo.req.HrTalkRulePageReqVo;
import com.huake.erp.hr.vo.req.HrTalkRuleUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkCandidateUserVo;
import com.huake.erp.hr.vo.resp.HrTalkRetentionRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRuleListRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRulePageRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRuleScopeVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysPostMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 面谈自动生成规则 服务实现类（GGXM-2771 重构 4b/4g：规则 CRUD（新口径字段）+ 行内启停 + 留存配置）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkRuleService extends ServiceImpl<HrTalkRuleMapper, HrTalkRule> {

    /**
     * 留存年限允许取值（B11：1/2/3/4/5 年）
     */
    private static final List<Integer> RETENTION_ALLOWED_YEARS = Arrays.asList(1, 2, 3, 4, 5);

    /**
     * 留存年限默认值（无配置兜底，B11）
     */
    private static final int RETENTION_DEFAULT_YEARS = 3;

    @Resource
    private HrTalkRuleMapper hrTalkRuleMapper;

    @Resource
    private HrTalkRuleScopeMapper hrTalkRuleScopeMapper;

    @Resource
    private HrTalkConfigMapper hrTalkConfigMapper;

    @Resource
    private HrTalkTemplateService hrTalkTemplateService;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysDeptMapper sysDeptMapper;

    @Resource
    private SysPostMapper sysPostMapper;

    /**
     * 查询规则下拉列表（配置页与排查用简单列表，含停用规则便于回显历史数据）
     *
     * @return 规则简要集合
     */
    public List<HrTalkRuleListRespVo> listEnabled() {
        List<HrTalkRule> rules = this.list(new LambdaQueryWrapper<HrTalkRule>()
                .orderByDesc(HrTalkRule::getCreateTime));
        return rules.stream().map(rule -> {
            HrTalkRuleListRespVo respVo = new HrTalkRuleListRespVo();
            respVo.setId(rule.getId());
            respVo.setRuleName(rule.getRuleName());
            respVo.setEnableStatus(rule.getEnableStatus());
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 分页查询面谈规则（启用在前，再按更新时间倒序；范围/主谈人换算名分页后批量组装）
     *
     * @param reqVo 查询条件
     * @return 规则分页数据
     */
    public Page<HrTalkRulePageRespVo> page(HrTalkRulePageReqVo reqVo) {
        // 1. 组装当前组织并分页查询
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        Page<HrTalkRulePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrTalkRulePageRespVo> result = hrTalkRuleMapper.page(page, reqVo);
        if (CollUtil.isEmpty(result.getRecords())) {
            return result;
        }
        // 2. 批量装载适用范围（一次 in 查询避免逐行访问）
        List<Long> ruleIds = result.getRecords().stream().map(HrTalkRulePageRespVo::getId).collect(Collectors.toList());
        List<HrTalkRuleScope> scopes = hrTalkRuleScopeMapper.selectList(new LambdaQueryWrapper<HrTalkRuleScope>()
                .in(HrTalkRuleScope::getRuleId, ruleIds));
        Map<Long, List<HrTalkRuleScope>> scopeGroup = scopes.stream()
                .collect(Collectors.groupingBy(HrTalkRuleScope::getRuleId));
        // 2.6 批量预载范围对象实时行（R-13：启用对象展示最新名称，禁用/删除回退快照并带状态标记）
        Set<Long> scopeDeptIds = new HashSet<>();
        Set<Long> scopePostIds = new HashSet<>();
        for (List<HrTalkRuleScope> ruleScopeList : scopeGroup.values()) {
            for (HrTalkRuleScope scope : ruleScopeList) {
                if (scope.getScopeId() == null) {
                    continue;
                }
                if (HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scope.getScopeType())) {
                    scopeDeptIds.add(scope.getScopeId());
                } else if (HrTalkRuleScopeTypeEnum.POST.getVal().equals(scope.getScopeType())) {
                    scopePostIds.add(scope.getScopeId());
                }
            }
        }
        Map<Long, SysDept> scopeDeptMap = scopeDeptIds.isEmpty() ? Map.of()
                : sysDeptMapper.selectBatchIds(scopeDeptIds).stream()
                        .collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (a, b) -> a));
        Map<Long, SysPost> scopePostMap = scopePostIds.isEmpty() ? Map.of()
                : sysPostMapper.selectBatchIds(scopePostIds).stream()
                        .collect(Collectors.toMap(SysPost::getPostId, Function.identity(), (a, b) -> a));
        // 3. 批量预载模板名（一次 in 查询建立 Map，循环内纯内存换算）
        List<Long> templateIds = result.getRecords().stream()
                .map(HrTalkRulePageRespVo::getTemplateId).filter(Objects::nonNull)
                .distinct().collect(Collectors.toList());
        Map<Long, String> templateNameMap = templateIds.isEmpty() ? Map.of()
                : hrTalkTemplateService.listByIds(templateIds).stream()
                        .collect(Collectors.toMap(HrTalkTemplate::getId, HrTalkTemplate::getTemplateName, (a, b) -> a));
        // 3.5 批量预载备选人员实时账号（R-13：启用人员展示最新姓名，禁用/删除回退快照并带状态标记）
        Set<Long> candidateUserIds = result.getRecords().stream()
                .map(HrTalkRulePageRespVo::getCandidateUsersJson)
                .filter(StringUtils::isNotBlank)
                .flatMap(json -> parseCandidateUsers(json).stream())
                .map(HrTalkCandidateUserVo::getUserId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, SysUser> candidateUserMap = candidateUserIds.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(candidateUserIds).stream()
                        .collect(Collectors.toMap(SysUser::getUserId, Function.identity(), (a, b) -> a));
        // 4. 组装每行（枚举名 + 范围 + 备选人员 JSON 反序列化）
        for (HrTalkRulePageRespVo record : result.getRecords()) {
            fillRow(record, scopeGroup.get(record.getId()), templateNameMap, candidateUserMap, scopeDeptMap, scopePostMap);
        }
        return result;
    }

    /**
     * 新增面谈规则（新口径校验 + scope 子表级联写入）
     *
     * @param reqVo 规则信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer insert(HrTalkRuleUpsertVo reqVo) {
        HrTalkPermissionUtil.check("hr:talk:task:config", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validateRule(reqVo);
        // 1. 组装实体与公共冗余
        HrTalkRule rule = buildEntity(reqVo);
        rule.setOrgId(simpleUser.getOrgId());
        // 新增即启用时记录启用时间：跑批"规则启用前已完成的触发申请不补生成"判定基准（R-11）
        if (HrTalkEnableStatusEnum.ENABLED.getVal().equals(rule.getEnableStatus())) {
            rule.setEnableTime(new Date());
        }
        // 2. 保存主表与适用范围
        this.save(rule);
        saveScopes(rule.getId(), reqVo.getScopeType(), reqVo.getScopes(), simpleUser.getOrgId());
        log.info("新增面谈规则完成, id={}, name={}", rule.getId(), rule.getRuleName());
        return 1;
    }

    /**
     * 修改面谈规则（新口径校验 + scope 子表重写；停用即时生效，已生成任务保留）
     *
     * @param reqVo 规则信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer update(HrTalkRuleUpsertVo reqVo) {
        HrTalkPermissionUtil.check("hr:talk:task:config", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        // 1. 校验存在与新口径合法性
        HrTalkRule oldRule = requireExists(reqVo.getId());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validateRule(reqVo);
        // 2. 更新主表与重写适用范围
        HrTalkRule rule = buildEntity(reqVo);
        // 编辑时重新启用也须刷新生成基准，普通编辑保留原启用时间。
        if (HrTalkEnableStatusEnum.ENABLED.getVal().equals(rule.getEnableStatus())
                && !HrTalkEnableStatusEnum.ENABLED.getVal().equals(oldRule.getEnableStatus())) {
            rule.setEnableTime(new Date());
        }
        this.updateById(rule);
        // 逻辑删除的历史范围仍占用唯一键，重写前必须物理删除。
        hrTalkRuleScopeMapper.physicalDeleteByRuleId(reqVo.getId());
        saveScopes(reqVo.getId(), reqVo.getScopeType(), reqVo.getScopes(), simpleUser.getOrgId());
        log.info("修改面谈规则完成, id={}", reqVo.getId());
        return 1;
    }

    /**
     * 规则行内启停（停用即时生效不再生成，已生成任务保留）
     *
     * @param reqVo 启停请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer enable(HrTalkEnableReqVo reqVo) {
        HrTalkPermissionUtil.check("hr:talk:task:config", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        HrTalkRule rule = requireExists(reqVo.getId());
        if (!HrTalkEnableStatusEnum.ENABLED.getVal().equals(reqVo.getEnableStatus())
                && !HrTalkEnableStatusEnum.DISABLED.getVal().equals(reqVo.getEnableStatus())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_NOT_EXISTS);
        }
        HrTalkRule update = new HrTalkRule();
        update.setId(rule.getId());
        update.setEnableStatus(reqVo.getEnableStatus());
        // 启用即刷新启用时间：跑批以此判定"规则启用前已完成的触发申请不补生成"（R-11）
        if (HrTalkEnableStatusEnum.ENABLED.getVal().equals(reqVo.getEnableStatus())) {
            update.setEnableTime(new Date());
        }
        this.updateById(update);
        log.info("面谈规则启停完成, id={}, enableStatus={}", rule.getId(), reqVo.getEnableStatus());
        return 1;
    }

    /**
     * 批量删除面谈规则（scope 级联删除；已生成任务的 trigger_rule_id 悬空可接受）
     *
     * @param ids 规则id集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer delete(List<Long> ids) {
        HrTalkPermissionUtil.check("hr:talk:task:config", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        if (CollUtil.isEmpty(ids)) {
            return 0;
        }
        // 1. 删除主表（逻辑删除）
        this.removeByIds(ids);
        // 2. 级联删除适用范围（逻辑删除）
        hrTalkRuleScopeMapper.delete(new LambdaQueryWrapper<HrTalkRuleScope>()
                .in(HrTalkRuleScope::getRuleId, ids));
        log.info("删除面谈规则完成, ids={}", ids);
        return 1;
    }

    /**
     * 查询留存配置（全局设置，无配置默认 3 年，B11）
     *
     * @return 保留年限
     */
    public HrTalkRetentionRespVo retentionDetail() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkRetentionRespVo respVo = new HrTalkRetentionRespVo();
        respVo.setRetainYears(RETENTION_DEFAULT_YEARS);
        HrTalkConfig config = hrTalkConfigMapper.selectOne(new LambdaQueryWrapper<HrTalkConfig>()
                .eq(HrTalkConfig::getTenantId, simpleUser.getTenantId())
                .last("LIMIT 1"));
        if (config != null && config.getRetainYears() != null) {
            respVo.setRetainYears(config.getRetainYears());
        }
        return respVo;
    }

    /**
     * 保存留存配置（仅 1/2/3/4/5 年；每租户一行按 uk 幂等）
     *
     * @param reqVo 保存请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer retentionSave(HrTalkRetentionSaveReqVo reqVo) {
        HrTalkPermissionUtil.check("hr:talk:task:config", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        if (!RETENTION_ALLOWED_YEARS.contains(reqVo.getRetainYears())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RETENTION_YEARS_ERROR);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkConfig config = hrTalkConfigMapper.selectOne(new LambdaQueryWrapper<HrTalkConfig>()
                .eq(HrTalkConfig::getTenantId, simpleUser.getTenantId())
                .last("LIMIT 1"));
        if (config == null) {
            config = new HrTalkConfig();
            config.setRetainYears(reqVo.getRetainYears());
            config.setTenantId(simpleUser.getTenantId());
            config.setOrgId(simpleUser.getOrgId());
            hrTalkConfigMapper.insert(config);
        } else {
            config.setRetainYears(reqVo.getRetainYears());
            hrTalkConfigMapper.updateById(config);
        }
        log.info("面谈留存配置保存完成, tenantId={}, retainYears={}", simpleUser.getTenantId(), reqVo.getRetainYears());
        return 1;
    }

    /**
     * 按租户读留存年限（留存清理 Job 用；无配置默认 3 年）
     *
     * @param tenantId 租户id
     * @return 保留年限
     */
    public int getRetainYears(Long tenantId) {
        HrTalkConfig config = hrTalkConfigMapper.selectOne(new LambdaQueryWrapper<HrTalkConfig>()
                .eq(HrTalkConfig::getTenantId, tenantId)
                .last("LIMIT 1"));
        return config != null && config.getRetainYears() != null ? config.getRetainYears() : RETENTION_DEFAULT_YEARS;
    }

    /**
     * 校验规则存在
     */
    private HrTalkRule requireExists(Long id) {
        HrTalkRule rule = this.getById(id);
        if (rule == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_NOT_EXISTS);
        }
        return rule;
    }

    /**
     * 新口径规则校验（B1/B7/B8②/B12）：
     * 场景禁选绩改面谈、任务生成时间（当天 HH:mm、类型2 时 N=1–999）、主谈人条件字段、适用范围具体值、模板启用
     */
    private void validateRule(HrTalkRuleUpsertVo reqVo) {
        // 1. 触发申请 5 值
        if (HrTalkTriggerApplyEnum.getByVal(reqVo.getTriggerApply()) == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_NOT_EXISTS);
        }
        // 2. 场景合法且自动规则禁选绩改面谈（B8②）
        if (HrTalkSceneEnum.getByVal(reqVo.getScene()) == null
                || HrTalkSceneEnum.PERFORMANCE_IMPROVE_TALK.getVal().equals(reqVo.getScene())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCENE_FORBIDDEN);
        }
        // 3. 任务生成时间：当天立即生成；类型2 时 N=1–999。
        if (!HrTalkPlanTimeTypeEnum.SAME_DAY.getVal().equals(reqVo.getPlanTimeType())
                && !HrTalkPlanTimeTypeEnum.OFFSET_DAY.getVal().equals(reqVo.getPlanTimeType())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_NOT_EXISTS);
        }
        if (HrTalkPlanTimeTypeEnum.OFFSET_DAY.getVal().equals(reqVo.getPlanTimeType())
                && (reqVo.getOffsetDays() == null || reqVo.getOffsetDays() < 1 || reqVo.getOffsetDays() > 999)) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCOPE_REQUIRED);
        }
        // 4. 主谈人条件字段（类型2 须部门、类型3 须人员，草稿 R-10）
        if (HrTalkInterviewerTypeEnum.DEPT_LEADER.getVal().equals(reqVo.getInterviewerType())
                && reqVo.getInterviewerDeptId() == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_INTERVIEWER_DEPT_REQUIRED);
        }
        if (HrTalkInterviewerTypeEnum.SPECIFIED_USER.getVal().equals(reqVo.getInterviewerType())
                && reqVo.getInterviewerUserId() == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_INTERVIEWER_USER_REQUIRED);
        }
        // 5. 适用范围：非全部员工时必须选择具体值（B7）
        Integer scopeType = reqVo.getScopeType();
        if (scopeType == null || HrTalkRuleScopeTypeEnum.getByVal(scopeType) == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCOPE_REQUIRED);
        }
        if (!HrTalkRuleScopeTypeEnum.ALL_EMPLOYEE.getVal().equals(scopeType)
                && CollUtil.isEmpty(reqVo.getScopes())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCOPE_REQUIRED);
        }
        // 6. 引用模板必须存在且启用（跑批生成时提纲快照容错，但规则维护期收紧）
        if (reqVo.getTemplateId() != null) {
            HrTalkTemplate template = hrTalkTemplateService.getById(reqVo.getTemplateId());
            if (template == null) {
                throw new ServiceException(HrErrorCode.HR_TALK_TEMPLATE_NOT_EXISTS);
            }
            if (!HrTalkEnableStatusEnum.ENABLED.getVal().equals(template.getEnableStatus())) {
                throw new ServiceException(HrErrorCode.HR_TALK_TEMPLATE_DISABLED);
            }
        }
        // 7. 引用对象启用校验（R-13：禁用/删除对象拦截保存，与编辑态红提示口径一致）
        validateRefObjectsEnabled(reqVo);
    }

    /**
     * 规则引用对象启用校验（R-13）：主谈人指定人员、部门负责人配置部门、备选人员、适用范围具体值
     * 均须未删除且启用（@TableLogic 过滤已删除行，查不到即视为已删除；状态列判禁用）
     */
    private void validateRefObjectsEnabled(HrTalkRuleUpsertVo reqVo) {
        // 1. 人员类（主谈人指定人员 + 备选人员）批量预载账号行
        Set<Long> userIds = new HashSet<>();
        if (HrTalkInterviewerTypeEnum.SPECIFIED_USER.getVal().equals(reqVo.getInterviewerType())
                && reqVo.getInterviewerUserId() != null) {
            userIds.add(reqVo.getInterviewerUserId());
        }
        if (CollUtil.isNotEmpty(reqVo.getCandidateUsers())) {
            reqVo.getCandidateUsers().stream().filter(candidate -> candidate.getUserId() != null)
                    .forEach(candidate -> userIds.add(candidate.getUserId()));
        }
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getUserId, Function.identity(), (a, b) -> a));
        // 2. 主谈人指定人员：禁用/删除拦截（姓名缺失时回退请求快照名提示）
        if (HrTalkInterviewerTypeEnum.SPECIFIED_USER.getVal().equals(reqVo.getInterviewerType())
                && reqVo.getInterviewerUserId() != null) {
            SysUser user = userMap.get(reqVo.getInterviewerUserId());
            if (user == null || Integer.valueOf(1).equals(user.getUserStatus())) {
                throw new ServiceException(HrErrorCode.HR_TALK_RULE_USER_DISABLED,
                        user != null ? user.getRealName() : StringUtils.defaultString(reqVo.getInterviewerUserName()));
            }
        }
        // 3. 备选人员：任一禁用/删除即拦截
        if (CollUtil.isNotEmpty(reqVo.getCandidateUsers())) {
            for (HrTalkCandidateUserVo candidate : reqVo.getCandidateUsers()) {
                SysUser user = candidate.getUserId() == null ? null : userMap.get(candidate.getUserId());
                if (user == null || Integer.valueOf(1).equals(user.getUserStatus())) {
                    throw new ServiceException(HrErrorCode.HR_TALK_RULE_USER_DISABLED,
                            user != null ? user.getRealName() : StringUtils.defaultString(candidate.getUserName()));
                }
            }
        }
        // 4. 部门负责人主谈人的配置部门：禁用/删除拦截
        if (HrTalkInterviewerTypeEnum.DEPT_LEADER.getVal().equals(reqVo.getInterviewerType())
                && reqVo.getInterviewerDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(reqVo.getInterviewerDeptId());
            if (dept == null || Integer.valueOf(1).equals(dept.getDeptStatus())) {
                throw new ServiceException(HrErrorCode.HR_TALK_RULE_DEPT_DISABLED,
                        dept != null ? dept.getDeptName() : StringUtils.defaultString(reqVo.getInterviewerDeptName()));
            }
        }
        // 5. 适用范围具体值（部门/岗位）：禁用/删除拦截（员工类型为枚举值恒定，无需校验）
        validateScopeObjectsEnabled(reqVo);
    }

    /**
     * 适用范围具体值启用校验（指定部门/指定岗位；批量预载后内存判定）
     */
    private void validateScopeObjectsEnabled(HrTalkRuleUpsertVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getScopes())) {
            return;
        }
        Set<Long> deptIds = reqVo.getScopes().stream()
                .filter(scope -> HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scope.getScopeType())
                        && scope.getScopeId() != null)
                .map(HrTalkRuleScopeVo::getScopeId).collect(Collectors.toSet());
        Set<Long> postIds = reqVo.getScopes().stream()
                .filter(scope -> HrTalkRuleScopeTypeEnum.POST.getVal().equals(scope.getScopeType())
                        && scope.getScopeId() != null)
                .map(HrTalkRuleScopeVo::getScopeId).collect(Collectors.toSet());
        Map<Long, SysDept> deptMap = deptIds.isEmpty() ? Map.of()
                : sysDeptMapper.selectBatchIds(deptIds).stream()
                        .collect(Collectors.toMap(SysDept::getDeptId, Function.identity(), (a, b) -> a));
        Map<Long, SysPost> postMap = postIds.isEmpty() ? Map.of()
                : sysPostMapper.selectBatchIds(postIds).stream()
                        .collect(Collectors.toMap(SysPost::getPostId, Function.identity(), (a, b) -> a));
        for (HrTalkRuleScopeVo scope : reqVo.getScopes()) {
            String name = StringUtils.defaultString(scope.getScopeName());
            if (HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scope.getScopeType())) {
                SysDept dept = scope.getScopeId() == null ? null : deptMap.get(scope.getScopeId());
                if (dept == null || Integer.valueOf(1).equals(dept.getDeptStatus())) {
                    throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCOPE_DISABLED,
                            dept != null ? dept.getDeptName() : name);
                }
            } else if (HrTalkRuleScopeTypeEnum.POST.getVal().equals(scope.getScopeType())) {
                SysPost post = scope.getScopeId() == null ? null : postMap.get(scope.getScopeId());
                if (post == null || Integer.valueOf(1).equals(post.getPostStatus())) {
                    throw new ServiceException(HrErrorCode.HR_TALK_RULE_SCOPE_DISABLED,
                            post != null ? post.getPostName() : name);
                }
            }
        }
    }

    /**
     * 请求转实体（业务字段复制；备选人员 JSON 序列化；当天偏移归零）
     */
    private HrTalkRule buildEntity(HrTalkRuleUpsertVo reqVo) {
        HrTalkRule rule = new HrTalkRule();
        rule.setId(reqVo.getId());
        rule.setRuleName(reqVo.getRuleName());
        rule.setEnableStatus(reqVo.getEnableStatus() != null
                ? reqVo.getEnableStatus() : HrTalkEnableStatusEnum.ENABLED.getVal());
        rule.setTriggerApply(reqVo.getTriggerApply());
        rule.setPlanTimeType(reqVo.getPlanTimeType());
        rule.setOffsetDays(HrTalkPlanTimeTypeEnum.OFFSET_DAY.getVal().equals(reqVo.getPlanTimeType())
                ? reqVo.getOffsetDays() : 0);
        rule.setPlanTime(HrTalkPlanTimeTypeEnum.SAME_DAY.getVal().equals(reqVo.getPlanTimeType())
                ? "00:00" : "02:00");
        rule.setPlanTimeEnd(reqVo.getPlanTimeEnd());
        rule.setScene(reqVo.getScene());
        rule.setTemplateId(reqVo.getTemplateId());
        rule.setInterviewerType(reqVo.getInterviewerType());
        rule.setInterviewerDeptId(reqVo.getInterviewerDeptId());
        rule.setInterviewerDeptName(reqVo.getInterviewerDeptName());
        rule.setInterviewerUserId(reqVo.getInterviewerUserId());
        rule.setInterviewerUserName(reqVo.getInterviewerUserName());
        // 清空时写入空数组，避免 null 被更新策略忽略而保留旧备选人员。
        rule.setCandidateUsers(CollUtil.isEmpty(reqVo.getCandidateUsers())
                ? "[]" : JSON.toJSONString(dedupeCandidateUsers(reqVo.getCandidateUsers())));
        rule.setDefaultHighRisk(reqVo.getDefaultHighRisk() != null ? reqVo.getDefaultHighRisk() : 0);
        rule.setDefaultNeedSign(reqVo.getDefaultNeedSign() != null ? reqVo.getDefaultNeedSign() : 0);
        rule.setScopeType(reqVo.getScopeType());
        return rule;
    }

    /**
     * 备选人员按账号 ID 去重（R-13：多选结果按 ID 去重，同一人员不得重复作为备选；保留首个出现顺序）
     */
    private List<HrTalkCandidateUserVo> dedupeCandidateUsers(List<HrTalkCandidateUserVo> candidates) {
        Set<Long> seen = new HashSet<>();
        return candidates.stream()
                .filter(candidate -> candidate.getUserId() != null && seen.add(candidate.getUserId()))
                .collect(Collectors.toList());
    }

    /**
     * 保存适用范围子表（全部员工不落行；同一对象按 scopeId 去重，R-13）
     */
    private void saveScopes(Long ruleId, Integer scopeType, List<HrTalkRuleScopeVo> scopes, Long orgId) {
        if (HrTalkRuleScopeTypeEnum.ALL_EMPLOYEE.getVal().equals(scopeType) || CollUtil.isEmpty(scopes)) {
            return;
        }
        Set<Long> seenScopeIds = new HashSet<>();
        List<HrTalkRuleScope> entities = scopes.stream()
                .filter(vo -> vo.getScopeId() != null && seenScopeIds.add(vo.getScopeId()))
                .map(vo -> {
                    HrTalkRuleScope scope = new HrTalkRuleScope();
                    scope.setRuleId(ruleId);
                    scope.setScopeType(vo.getScopeType());
                    scope.setScopeId(vo.getScopeId());
                    scope.setScopeName(vo.getScopeName());
                    scope.setOrgId(orgId);
                    return scope;
                }).collect(Collectors.toList());
        hrTalkRuleScopeMapper.insert(entities);
    }

    /**
     * 填充分页行（枚举名/范围/备选人员/模板名，全部走预载 Map 与 JSON 反序列化；R-13：启用对象展示最新名称，
     * 禁用/删除对象保留快照并回传状态标记 0 正常 1 已禁用 2 已删除，供前端标记"已删除"）
     */
    private void fillRow(HrTalkRulePageRespVo record, List<HrTalkRuleScope> ruleScopes,
                         Map<Long, String> templateNameMap, Map<Long, SysUser> candidateUserMap,
                         Map<Long, SysDept> scopeDeptMap, Map<Long, SysPost> scopePostMap) {
        HrTalkTriggerApplyEnum apply = HrTalkTriggerApplyEnum.getByVal(record.getTriggerApply());
        record.setTriggerApplyName(apply != null ? apply.getDesc() : null);
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(record.getScene());
        record.setSceneName(scene != null ? scene.getDesc() : null);
        HrTalkEnableStatusEnum status = HrTalkEnableStatusEnum.getByVal(record.getEnableStatus());
        record.setEnableStatusName(status != null ? status.getDesc() : null);
        HrTalkInterviewerTypeEnum interviewerType = HrTalkInterviewerTypeEnum.getByVal(record.getInterviewerType());
        record.setInterviewerTypeName(interviewerType != null ? interviewerType.getDesc() : null);
        HrTalkRuleScopeTypeEnum scopeType = HrTalkRuleScopeTypeEnum.getByVal(record.getScopeType());
        record.setScopeTypeName(scopeType != null ? scopeType.getDesc() : null);
        if (record.getTemplateId() != null) {
            record.setTemplateName(templateNameMap.get(record.getTemplateId()));
        }
        // 备选人员 JSON 反序列化（容错：格式异常按空集合），并按实时账号行回填最新姓名与状态
        try {
            if (StringUtils.isNotBlank(record.getCandidateUsersJson())) {
                List<HrTalkCandidateUserVo> candidates = parseCandidateUsers(record.getCandidateUsersJson());
                candidates.forEach(candidate -> fillCandidateStatus(candidate, candidateUserMap));
                record.setCandidateUsers(candidates);
            } else {
                record.setCandidateUsers(new ArrayList<>());
            }
        } catch (Exception e) {
            log.warn("规则备选人员JSON解析失败, ruleId={}", record.getId(), e);
            record.setCandidateUsers(new ArrayList<>());
        }
        if (CollUtil.isNotEmpty(ruleScopes)) {
            record.setScopes(ruleScopes.stream().map(scope ->
                    fillScopeStatus(scope, scopeDeptMap, scopePostMap)).collect(Collectors.toList()));
        } else {
            record.setScopes(new ArrayList<>());
        }
    }

    /**
     * 解析备选人员 JSON 数组（容错：格式异常按空集合）
     */
    private List<HrTalkCandidateUserVo> parseCandidateUsers(String candidateUsers) {
        if (StringUtils.isBlank(candidateUsers)) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(candidateUsers).toJavaList(HrTalkCandidateUserVo.class);
        } catch (Exception e) {
            log.warn("规则备选人员JSON解析失败, 忽略备选, raw={}", candidateUsers, e);
            return new ArrayList<>();
        }
    }

    /**
     * 回填备选人员实时姓名与状态（启用→最新姓名；禁用→快照+1；删除/账号不存在→快照+2）
     */
    private void fillCandidateStatus(HrTalkCandidateUserVo candidate, Map<Long, SysUser> candidateUserMap) {
        SysUser user = candidate.getUserId() == null ? null : candidateUserMap.get(candidate.getUserId());
        if (user == null) {
            candidate.setStatus(2);
            return;
        }
        if (Integer.valueOf(1).equals(user.getUserStatus())) {
            candidate.setStatus(1);
            return;
        }
        candidate.setStatus(0);
        candidate.setUserName(user.getRealName());
    }

    /**
     * 回填适用范围对象实时名称与状态（部门/岗位启用→最新名称；禁用→快照+1；删除→快照+2；员工类型为枚举恒定 0）
     */
    private HrTalkRuleScopeVo fillScopeStatus(HrTalkRuleScope scope, Map<Long, SysDept> scopeDeptMap,
                                              Map<Long, SysPost> scopePostMap) {
        HrTalkRuleScopeVo vo = new HrTalkRuleScopeVo();
        vo.setScopeType(scope.getScopeType());
        vo.setScopeId(scope.getScopeId());
        vo.setScopeName(scope.getScopeName());
        vo.setStatus(0);
        if (HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scope.getScopeType())) {
            SysDept dept = scope.getScopeId() == null ? null : scopeDeptMap.get(scope.getScopeId());
            if (dept == null) {
                vo.setStatus(2);
            } else if (Integer.valueOf(1).equals(dept.getDeptStatus())) {
                vo.setStatus(1);
            } else {
                vo.setScopeName(dept.getDeptName());
            }
        } else if (HrTalkRuleScopeTypeEnum.POST.getVal().equals(scope.getScopeType())) {
            SysPost post = scope.getScopeId() == null ? null : scopePostMap.get(scope.getScopeId());
            if (post == null) {
                vo.setStatus(2);
            } else if (Integer.valueOf(1).equals(post.getPostStatus())) {
                vo.setStatus(1);
            } else {
                vo.setScopeName(post.getPostName());
            }
        }
        return vo;
    }
}
