package com.huake.erp.security.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.agent.AgentAuditWriter;
import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.system.entity.AgentAuditLog;
import com.huake.erp.security.dao.AgentAuditLogMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAuditLogDto;
import com.huake.erp.security.model.agent.AgentAuditPageReqVo;
import com.huake.erp.security.model.agent.AgentAuditRespVo;
import com.huake.erp.model.base.constants.AgentCons;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Set;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * AI Agent 操作审计：写入（主服务直接写库）与查询（令牌管理）
 *
 * <p>审计只增不删，不提供任何删除接口。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Service
public class AgentAuditService implements AgentAuditWriter {


    @Resource
    private AgentAuditLogMapper auditLogMapper;

    @Resource
    @Lazy
    private AgentTeamService teamService;

    /**
     * 写入审计（主服务与邮件服务内部接口共用）；失败只记 ERROR 日志
     *
     * @param logDto 审计记录
     */
    @Override
    public void write(AgentAuditLogDto logDto) {
        try {
            AgentAuditLog entity = new AgentAuditLog();
            BeanUtils.copyProperties(logDto, entity);
            // 显式填充公共字段：内部接口调用时没有登录上下文，避免自动填充与租户拦截依赖当前用户
            entity.setTenantId(logDto.getTenantId());
            entity.setCreateBy(logDto.getUserId());
            entity.setUpdateBy(logDto.getUserId());
            auditLogMapper.insert(entity);
        } catch (Exception e) {
            log.error("AGENT_AUDIT_WRITE_FAIL action={}, traceId={}, error={}", logDto.getAction(), logDto.getTraceId(),
                    e.getMessage(), e);
        }
    }

    /**
     * 审计分页：默认只看本人在当前组织的操作；范围为 TEAM 时看本人与数据权限内下级的操作
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    public AgentPageRespVo<AgentAuditRespVo> page(AgentAuditPageReqVo reqVo) {
        int pageNum = AgentPageUtil.pageNum(reqVo.getPageNum());
        int pageSize = AgentPageUtil.pageSize(reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.getOrgId() == null || user.getUserId() == null) {
            return AgentPageRespVo.of(Collections.emptyList(), pageNum, pageSize, 0);
        }
        Collection<Long> userIds = auditUserIds(user, reqVo.getScope(), reqVo.getUserIdList());
        if (userIds.isEmpty()) {
            return AgentPageRespVo.of(Collections.emptyList(), pageNum, pageSize, 0);
        }
        LambdaQueryWrapper<AgentAuditLog> wrapper = new LambdaQueryWrapper<AgentAuditLog>()
                .eq(AgentAuditLog::getOrgId, user.getOrgId())
                // 按用户过滤可走 (tenant_id, org_id, user_id, create_time) 索引
                .in(AgentAuditLog::getUserId, userIds)
                .eq(reqVo.getTokenId() != null, AgentAuditLog::getTokenId, reqVo.getTokenId())
                .in(CollUtil.isNotEmpty(reqVo.getAgentNameList()), AgentAuditLog::getAgentName, reqVo.getAgentNameList())
                .in(CollUtil.isNotEmpty(reqVo.getOperationList()), AgentAuditLog::getOperation, reqVo.getOperationList())
                .in(CollUtil.isNotEmpty(reqVo.getResultList()), AgentAuditLog::getResult, reqVo.getResultList())
                .eq(CharSequenceUtil.isNotBlank(reqVo.getAction()), AgentAuditLog::getAction, reqVo.getAction())
                .eq(CharSequenceUtil.isNotBlank(reqVo.getTargetType()), AgentAuditLog::getTargetType, reqVo.getTargetType())
                .and(CharSequenceUtil.isNotBlank(reqVo.getKeyword()), w -> w
                        .like(AgentAuditLog::getTargetName, reqVo.getKeyword().trim())
                        .or()
                        .like(AgentAuditLog::getUserPrompt, reqVo.getKeyword().trim())
                        .or()
                        .like(AgentAuditLog::getTraceId, reqVo.getKeyword().trim()))
                .ge(CharSequenceUtil.isNotBlank(reqVo.getStartTime()), AgentAuditLog::getCreateTime,
                        CharSequenceUtil.isNotBlank(reqVo.getStartTime()) ? DateUtil.parse(reqVo.getStartTime()) : null)
                .le(CharSequenceUtil.isNotBlank(reqVo.getEndTime()), AgentAuditLog::getCreateTime,
                        CharSequenceUtil.isNotBlank(reqVo.getEndTime()) ? DateUtil.parse(reqVo.getEndTime()) : null)
                .orderByDesc(AgentAuditLog::getCreateTime);
        Page<AgentAuditLog> page = auditLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<AgentAuditRespVo> list = page.getRecords().stream().map(this::toRespVo).collect(Collectors.toList());
        return AgentPageRespVo.of(list, pageNum, pageSize, page.getTotal());
    }

    /**
     * 操作记录可查看的用户：本人；TEAM 时为数据权限内的用户，人员筛选只在其中生效
     */
    private Collection<Long> auditUserIds(SecurityUserInfo user, String scope, Collection<Long> userIdList) {
        if (!AgentCons.AUDIT_SCOPE_TEAM.equals(scope)) {
            return Collections.singletonList(user.getUserId());
        }
        Set<Long> scopeIds = teamService.scopeUsers().keySet();
        if (CollUtil.isEmpty(userIdList)) {
            return scopeIds;
        }
        return userIdList.stream().filter(scopeIds::contains).collect(Collectors.toSet());
    }

    private AgentAuditRespVo toRespVo(AgentAuditLog entity) {
        AgentAuditRespVo vo = new AgentAuditRespVo();
        BeanUtils.copyProperties(entity, vo);
        vo.setCreateTime(entity.getCreateTime() == null ? null : DateUtil.formatDateTime(entity.getCreateTime()));
        return vo;
    }
}
