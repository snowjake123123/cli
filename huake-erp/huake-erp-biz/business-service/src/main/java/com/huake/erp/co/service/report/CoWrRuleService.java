package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRuleCcMapper;
import com.huake.erp.co.dao.report.CoWrRuleChainMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.dao.report.CoWrRuleScopeMapper;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleCc;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import com.huake.erp.co.entity.report.CoWrRuleScope;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.ReceiveTypeEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.vo.req.report.CoWrRuleCcVo;
import com.huake.erp.co.vo.req.report.CoWrRuleChainVo;
import com.huake.erp.co.vo.req.report.CoWrRuleEnableReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleMembersReqVo;
import com.huake.erp.co.vo.req.report.CoWrRulePageReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleConflictRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRulePageRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.workflow.service.PcsDeProcInstService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工作报告中心-规则服务
 * <p>
 * 负责规则的分页、保存、启停、删除、适用范围命中人员预览、冲突检测与详情查询；
 * 保存时校验适用范围、规则名唯一与部门/岗位/角色冲突，并在启用前做可解析性校验。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrRuleService extends ServiceImpl<CoWrRuleMapper, CoWrRule> {

    /**
     * 未配置展示占位
     */
    private static final String EMPTY_PLACEHOLDER = "—";

    @Resource
    private CoWrRuleScopeMapper coWrRuleScopeMapper;

    @Resource
    private CoWrRuleChainMapper coWrRuleChainMapper;

    @Resource
    private CoWrRuleCcMapper coWrRuleCcMapper;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    @Resource
    private CoWrLogService coWrLogService;

    @Resource
    private PcsDeProcInstService pcsDeProcInstService;

    /**
     * 规则分页查询
     *
     * @param reqVo 查询参数
     * @return 规则分页结果
     */
    public BaseResult<Page<CoWrRulePageRespVo>> page(CoWrRulePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrRulePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoWrRulePageRespVo> result = baseMapper.page(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (CoWrRulePageRespVo vo : result.getRecords()) {
                ReportTypeEnum type = ReportTypeEnum.of(vo.getReportType());
                vo.setReportTypeName(type == null ? null : type.getDesc());
                vo.setDeptNames(blankToDash(vo.getDeptNames()));
                vo.setPostNames(blankToDash(vo.getPostNames()));
                vo.setRoleNames(blankToDash(vo.getRoleNames()));
                vo.setUserNames(blankToDash(vo.getUserNames()));
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 规则列表动态漏斗查询
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(CoWrRulePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrFunnelItemVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnel(page, reqVo));
    }

    /**
     * 保存规则（新增或修改）
     *
     * @param reqVo 保存参数
     * @return 规则ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(CoWrRuleSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        // R-01 适用范围至少一项
        if (CollUtil.isEmpty(reqVo.getScopeList())) {
            throw new ServiceException(WrErrorCode.WR_SCOPE_REQUIRED);
        }
        if (reqVo.getReportType() == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告类型不能为空");
        }
        // D-06/R-31 规则名同组织同报告类型唯一
        if (ruleMatchEngine.ruleNameExists(orgId, reqVo.getReportType(), reqVo.getRuleName(), reqVo.getRuleId())) {
            throw new ServiceException(WrErrorCode.WR_RULE_NAME_EXISTS);
        }
        // R-02/D-04 冲突校验：conflict 已是完整提示，避免再次拼接导致提示语重复
        String conflict = ruleMatchEngine.conflictCheck(reqVo);
        if (CharSequenceUtil.isNotBlank(conflict)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, conflict);
        }
        boolean isNew = JHLongUtil.isNullOrZero(reqVo.getRuleId());
        CoWrRule rule;
        if (isNew) {
            rule = new CoWrRule();
            rule.setOrgId(orgId);
            rule.setStatus(0);
            rule.setRuleVersion(1);
            rule.setCreateName(simpleUser == null ? null : simpleUser.getRealName());
        } else {
            rule = baseMapper.selectById(reqVo.getRuleId());
            if (rule == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "规则不存在");
            }
            if (Objects.equals(rule.getStatus(), 1)) {
                throw new ServiceException(WrErrorCode.WR_RULE_ENABLE_NOT_EDIT);
            }
            rule.setRuleVersion(rule.getRuleVersion() == null ? 1 : rule.getRuleVersion() + 1);
        }
        rule.setRuleName(reqVo.getRuleName());
        rule.setReportType(reqVo.getReportType());
        rule.setDeadlineOffsetDays(reqVo.getDeadlineOffsetDays());
        rule.setDeadlineTime(reqVo.getDeadlineTime());
        rule.setAutoArchiveDays(reqVo.getAutoArchiveDays());
        rule.setSubmitModes(joinInts(reqVo.getSubmitModes()));
        rule.setAllowFileTypes(joinStrings(reqVo.getAllowFileTypes()));
        rule.setPrimaryFileMaxMb(reqVo.getPrimaryFileMaxMb());
        rule.setAttachMaxMb(reqVo.getAttachMaxMb());
        rule.setFlowModelId(reqVo.getFlowModelId());
        rule.setFlowModelName(reqVo.getFlowModelName());
        if (isProjectPlan(reqVo.getReportType())) {
            // 项目方案规则必须绑定可用且已部署的审批流程
            validateFlowModel(reqVo.getFlowModelId());
        }
        rule.setRemindNodes(reqVo.getRemindNodes());
        rule.setOverdueIntervalHours(reqVo.getOverdueIntervalHours());
        rule.setOverdueMaxTimes(reqVo.getOverdueMaxTimes());
        saveOrUpdate(rule);
        Long ruleId = rule.getRuleId();
        // 明细先删后加
        if (!isNew) {
            coWrRuleScopeMapper.deleteByRuleIds(Collections.singletonList(ruleId));
            coWrRuleChainMapper.deleteByRuleId(ruleId);
            coWrRuleCcMapper.deleteByRuleId(ruleId);
        }
        saveScopes(ruleId, orgId, reqVo.getScopeList());
        saveChains(ruleId, orgId, reqVo.getChainList());
        saveCcs(ruleId, orgId, reqVo.getCcList());
        coWrLogService.record(LogObjectTypeEnum.RULE.getCode(), ruleId, rule.getRuleName(),
                isNew ? "新增" : "修改", null);
        return BaseResult.ofSuccess(ruleId);
    }

    /**
     * 启用规则
     *
     * @param reqVo 启用参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> enable(CoWrRuleEnableReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getRuleIds())) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        for (Long ruleId : reqVo.getRuleIds()) {
            CoWrRule rule = baseMapper.selectById(ruleId);
            if (rule == null) {
                continue;
            }
            validateEnable(rule, orgId);
            rule.setStatus(1);
            updateById(rule);
            coWrLogService.record(LogObjectTypeEnum.RULE.getCode(), ruleId, rule.getRuleName(), "启用", null);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 停用规则
     *
     * @param reqVo 停用参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> disable(CoWrRuleEnableReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getRuleIds())) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long ruleId : reqVo.getRuleIds()) {
            CoWrRule rule = baseMapper.selectById(ruleId);
            if (rule == null) {
                continue;
            }
            rule.setStatus(0);
            updateById(rule);
            coWrLogService.record(LogObjectTypeEnum.RULE.getCode(), ruleId, rule.getRuleName(), "停用", null);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除规则（启用态阻断）
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(CoWrRuleIdReqVo reqVo) {
        List<Long> ruleIds = reqVo.getRuleIds();
        if (CollUtil.isEmpty(ruleIds)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long ruleId : ruleIds) {
            CoWrRule rule = baseMapper.selectById(ruleId);
            if (rule == null) {
                continue;
            }
            if (Objects.equals(rule.getStatus(), 1)) {
                throw new ServiceException(WrErrorCode.WR_RULE_ENABLE_NOT_DELETE);
            }
        }
        coWrRuleScopeMapper.deleteByRuleIds(ruleIds);
        for (Long ruleId : ruleIds) {
            coWrRuleChainMapper.deleteByRuleId(ruleId);
            coWrRuleCcMapper.deleteByRuleId(ruleId);
            CoWrRule rule = baseMapper.selectById(ruleId);
            if (rule != null) {
                // 逻辑删除会写入 delete_flag=1，先清理同唯一键的历史删除记录，避免撞 uk_ten_org_type_name
                baseMapper.physicalDeleteDeletedDuplicates(rule.getTenantId(), rule.getOrgId(),
                        rule.getReportType(), rule.getRuleName());
                coWrLogService.record(LogObjectTypeEnum.RULE.getCode(), ruleId, rule.getRuleName(), "删除", null);
            }
        }
        baseMapper.deleteBatchIds(ruleIds);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 适用人员预览
     *
     * @param reqVo 查询参数
     * @return 命中人员列表
     */
    public BaseResult<List<CoWrRuleMemberRespVo>> members(CoWrRuleMembersReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        List<CoWrRuleScopeVo> scopeList = reqVo.getScopeList();
        if (CollUtil.isEmpty(scopeList) && JHLongUtil.isNotNullOrZero(reqVo.getRuleId())) {
            scopeList = convertScopes(coWrRuleScopeMapper.selectByRuleId(reqVo.getRuleId()));
        }
        return BaseResult.ofSuccess(ruleMatchEngine.hitMembers(scopeList, orgId));
    }

    /**
     * 规则冲突检测
     *
     * @param reqVo 待校验规则
     * @return 冲突检测结果
     */
    public BaseResult<CoWrRuleConflictRespVo> conflictCheck(CoWrRuleSaveReqVo reqVo) {
        String message = ruleMatchEngine.conflictCheck(reqVo);
        CoWrRuleConflictRespVo respVo = new CoWrRuleConflictRespVo();
        respVo.setConflict(CharSequenceUtil.isNotBlank(message));
        respVo.setMessage(message);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 规则详情
     *
     * @param ruleId 规则ID
     * @return 规则详情
     */
    public BaseResult<CoWrRuleDetailRespVo> detail(Long ruleId) {
        CoWrRule rule = baseMapper.selectById(ruleId);
        if (rule == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "规则不存在");
        }
        CoWrRuleDetailRespVo respVo = new CoWrRuleDetailRespVo();
        respVo.setRuleId(rule.getRuleId());
        respVo.setOrgId(rule.getOrgId());
        respVo.setRuleName(rule.getRuleName());
        respVo.setReportType(rule.getReportType());
        respVo.setDeadlineOffsetDays(rule.getDeadlineOffsetDays());
        respVo.setDeadlineTime(rule.getDeadlineTime());
        respVo.setAutoArchiveDays(rule.getAutoArchiveDays());
        respVo.setSubmitModes(rule.getSubmitModes());
        respVo.setAllowFileTypes(rule.getAllowFileTypes());
        respVo.setPrimaryFileMaxMb(rule.getPrimaryFileMaxMb());
        respVo.setAttachMaxMb(rule.getAttachMaxMb());
        respVo.setFlowModelId(rule.getFlowModelId());
        respVo.setFlowModelName(rule.getFlowModelName());
        respVo.setRemindNodes(rule.getRemindNodes());
        respVo.setOverdueIntervalHours(rule.getOverdueIntervalHours());
        respVo.setOverdueMaxTimes(rule.getOverdueMaxTimes());
        respVo.setStatus(rule.getStatus());
        respVo.setRuleVersion(rule.getRuleVersion());
        respVo.setCreateName(rule.getCreateName());
        respVo.setScopeList(convertScopes(coWrRuleScopeMapper.selectByRuleId(ruleId)));
        respVo.setChainList(convertChains(coWrRuleChainMapper.selectByRuleId(ruleId)));
        respVo.setCcList(convertCcs(coWrRuleCcMapper.selectByRuleId(ruleId)));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 启用前校验：汇报链、命中成员、冲突、规则名占用
     *
     * @param rule  规则
     * @param orgId 组织ID
     */
    private void validateEnable(CoWrRule rule, Long orgId) {
        if (isProjectPlan(rule.getReportType())) {
            // 项目方案规则无汇报链，改为校验绑定的审批流程可用且已部署
            validateFlowModel(rule.getFlowModelId());
        } else {
            validateChains(rule);
        }
        List<CoWrRuleMemberRespVo> members = ruleMatchEngine.hitMembers(rule);
        if (CollUtil.isEmpty(members)) {
            throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, "适用范围内没有在职成员");
        }
        CoWrRuleSaveReqVo saveReqVo = new CoWrRuleSaveReqVo();
        saveReqVo.setRuleId(rule.getRuleId());
        saveReqVo.setReportType(rule.getReportType());
        saveReqVo.setScopeList(convertScopes(coWrRuleScopeMapper.selectByRuleId(rule.getRuleId())));
        String conflict = ruleMatchEngine.conflictCheck(saveReqVo);
        if (CharSequenceUtil.isNotBlank(conflict)) {
            throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, conflict);
        }
        if (ruleMatchEngine.ruleNameExists(orgId, rule.getReportType(), rule.getRuleName(), rule.getRuleId())) {
            throw new ServiceException(WrErrorCode.WR_RULE_NAME_EXISTS);
        }
    }

    /**
     * 校验汇报链（非项目方案规则）
     *
     * @param rule 规则
     */
    private void validateChains(CoWrRule rule) {
        List<CoWrRuleChain> chains = coWrRuleChainMapper.selectByRuleId(rule.getRuleId());
        if (CollUtil.isEmpty(chains)) {
            throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, "请至少配置一行汇报链");
        }
        for (CoWrRuleChain chain : chains) {
            ReceiveTypeEnum receiveType = ReceiveTypeEnum.of(chain.getReceiveType());
            if (receiveType == ReceiveTypeEnum.DESIGNATED_POST || receiveType == ReceiveTypeEnum.DESIGNATED_USER) {
                if (JHLongUtil.isNullOrZero(chain.getTargetId())) {
                    throw new ServiceException(WrErrorCode.WR_CHAIN_TARGET_REQUIRED);
                }
            }
        }
    }

    /**
     * 校验绑定的审批流程可用且已部署
     *
     * @param flowModelId 流程模型ID
     */
    private void validateFlowModel(Long flowModelId) {
        if (JHLongUtil.isNullOrZero(flowModelId)) {
            throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, "请绑定可用且已部署的审批流程");
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user == null ? null : user.getOrgId();
        // 部署状态以 pcs_de_proc_inst 是否存在当前组织的启用实例为准
        Long deployedCount = pcsDeProcInstService.count(new LambdaQueryWrapper<PcsDeProcInst>()
                .eq(PcsDeProcInst::getModelId, flowModelId)
                .eq(orgId != null, PcsDeProcInst::getOrgId, orgId)
                .eq(PcsDeProcInst::getIsEnabled, Boolean.TRUE));
        if (deployedCount == null || deployedCount <= 0) {
            throw new ServiceException(WrErrorCode.WR_ENABLE_VALIDATE_FAIL, "请绑定可用且已部署的审批流程");
        }
    }

    /**
     * 是否项目方案规则
     *
     * @param reportType 报告类型
     * @return true-项目方案
     */
    private boolean isProjectPlan(Integer reportType) {
        return Objects.equals(reportType, ReportTypeEnum.PROJECT_PLAN.getCode());
    }

    /**
     * 保存适用范围明细
     *
     * @param ruleId    规则ID
     * @param orgId     组织ID
     * @param scopeList 明细
     */
    private void saveScopes(Long ruleId, Long orgId, List<CoWrRuleScopeVo> scopeList) {
        if (CollUtil.isEmpty(scopeList)) {
            return;
        }
        for (CoWrRuleScopeVo scopeVo : scopeList) {
            CoWrRuleScope scope = new CoWrRuleScope();
            scope.setRuleId(ruleId);
            scope.setOrgId(orgId);
            scope.setScopeType(scopeVo.getScopeType());
            scope.setTargetId(scopeVo.getTargetId());
            scope.setTargetName(scopeVo.getTargetName());
            coWrRuleScopeMapper.insert(scope);
        }
    }

    /**
     * 保存汇报链明细
     *
     * @param ruleId    规则ID
     * @param orgId     组织ID
     * @param chainList 明细
     */
    private void saveChains(Long ruleId, Long orgId, List<CoWrRuleChainVo> chainList) {
        if (CollUtil.isEmpty(chainList)) {
            return;
        }
        int seq = 1;
        for (CoWrRuleChainVo chainVo : chainList) {
            CoWrRuleChain chain = new CoWrRuleChain();
            chain.setRuleId(ruleId);
            chain.setOrgId(orgId);
            chain.setSeq(chainVo.getSeq() == null ? seq : chainVo.getSeq());
            chain.setReceiveType(chainVo.getReceiveType());
            chain.setLevelN(chainVo.getLevelN());
            chain.setTargetId(chainVo.getTargetId());
            chain.setTargetName(chainVo.getTargetName());
            chain.setReviewFlag(chainVo.getReviewFlag());
            coWrRuleChainMapper.insert(chain);
            seq++;
        }
    }

    /**
     * 保存抄送人明细
     *
     * @param ruleId 规则ID
     * @param orgId  组织ID
     * @param ccList 明细
     */
    private void saveCcs(Long ruleId, Long orgId, List<CoWrRuleCcVo> ccList) {
        if (CollUtil.isEmpty(ccList)) {
            return;
        }
        for (CoWrRuleCcVo ccVo : ccList) {
            CoWrRuleCc cc = new CoWrRuleCc();
            cc.setRuleId(ruleId);
            cc.setOrgId(orgId);
            cc.setTargetId(ccVo.getTargetId());
            cc.setTargetName(ccVo.getTargetName());
            coWrRuleCcMapper.insert(cc);
        }
    }

    /**
     * 范围实体转请求 VO
     *
     * @param scopes 范围实体
     * @return 范围请求 VO
     */
    private List<CoWrRuleScopeVo> convertScopes(List<CoWrRuleScope> scopes) {
        if (CollUtil.isEmpty(scopes)) {
            return Collections.emptyList();
        }
        List<CoWrRuleScopeVo> list = new ArrayList<>(scopes.size());
        for (CoWrRuleScope scope : scopes) {
            CoWrRuleScopeVo vo = new CoWrRuleScopeVo();
            vo.setScopeType(scope.getScopeType());
            vo.setTargetId(scope.getTargetId());
            vo.setTargetName(scope.getTargetName());
            list.add(vo);
        }
        return list;
    }

    /**
     * 汇报链实体转请求 VO
     *
     * @param chains 汇报链实体
     * @return 汇报链请求 VO
     */
    private List<CoWrRuleChainVo> convertChains(List<CoWrRuleChain> chains) {
        if (CollUtil.isEmpty(chains)) {
            return Collections.emptyList();
        }
        List<CoWrRuleChainVo> list = new ArrayList<>(chains.size());
        for (CoWrRuleChain chain : chains) {
            CoWrRuleChainVo vo = new CoWrRuleChainVo();
            vo.setSeq(chain.getSeq());
            vo.setReceiveType(chain.getReceiveType());
            vo.setLevelN(chain.getLevelN());
            vo.setTargetId(chain.getTargetId());
            vo.setTargetName(chain.getTargetName());
            vo.setReviewFlag(chain.getReviewFlag());
            list.add(vo);
        }
        return list;
    }

    /**
     * 抄送实体转请求 VO
     *
     * @param ccs 抄送实体
     * @return 抄送请求 VO
     */
    private List<CoWrRuleCcVo> convertCcs(List<CoWrRuleCc> ccs) {
        if (CollUtil.isEmpty(ccs)) {
            return Collections.emptyList();
        }
        List<CoWrRuleCcVo> list = new ArrayList<>(ccs.size());
        for (CoWrRuleCc cc : ccs) {
            CoWrRuleCcVo vo = new CoWrRuleCcVo();
            vo.setTargetId(cc.getTargetId());
            vo.setTargetName(cc.getTargetName());
            list.add(vo);
        }
        return list;
    }

    /**
     * Integer 集合拼接逗号串
     *
     * @param list 集合
     * @return 逗号分隔串
     */
    private String joinInts(List<Integer> list) {
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return list.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 字符串集合拼接逗号串
     *
     * @param list 集合
     * @return 逗号分隔串
     */
    private String joinStrings(List<String> list) {
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return String.join(",", list);
    }

    /**
     * 空串转占位符
     *
     * @param value 原值
     * @return 非空原值或占位符
     */
    private String blankToDash(String value) {
        return CharSequenceUtil.isBlank(value) ? EMPTY_PLACEHOLDER : value;
    }
}
