package com.huake.erp.follower.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.follower.dao.FollowerDirectRuleMapper;
import com.huake.erp.follower.entity.FollowerDirectRule;
import com.huake.erp.follower.vo.req.FollowerConfigSaveReqVo;
import com.huake.erp.follower.vo.resp.FollowerConfigRespVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 定向分配规则服务
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerDirectRuleService extends ServiceImpl<FollowerDirectRuleMapper, FollowerDirectRule> {

    @Resource
    private FollowerUserService followerUserService;

    /**
     * 根据配置ID查询规则列表
     *
     * @param configId 配置ID
     * @return 规则列表
     */
    public List<FollowerDirectRule> getRulesByConfigId(Long configId) {
        return baseMapper.selectByConfigId(configId);
    }

    /**
     * 保存定向分配规则
     *
     * @param configId 配置ID
     * @param rules    规则列表
     * @param user     当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveRules(Long configId, List<FollowerConfigSaveReqVo.FollowerDirectRuleReqVo> rules, SecurityUserInfo user) {
        // 先删除旧数据
        baseMapper.deleteByConfigId(configId);

        if (rules == null || rules.isEmpty()) {
            return;
        }

        // 批量插入新数据
        List<FollowerDirectRule> list = new ArrayList<>();
        int priority = 1;
        for (FollowerConfigSaveReqVo.FollowerDirectRuleReqVo ruleVo : rules) {
            FollowerDirectRule entity = new FollowerDirectRule();
            entity.setId(ruleVo.getId());
            entity.setConfigId(configId);
            entity.setPriority(priority++);
            entity.setTargetType(ruleVo.getTargetType());
            entity.setTargetIds(JSONUtil.toJsonStr(ruleVo.getTargetIds()));
            entity.setFollowerIds(JSONUtil.toJsonStr(ruleVo.getFollowerIds()));
            entity.setOrgId(user.getOrgId());
            entity.setTenantId(user.getTenantId());
            entity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            entity.setCreateBy(user.getUserId());
            entity.setCreateTime(new Date());
            entity.setUpdateBy(user.getUserId());
            entity.setUpdateTime(new Date());
            list.add(entity);
        }

        if (!list.isEmpty()) {
            baseMapper.batchInsert(list);
        }
    }

    /**
     * 根据配置ID删除
     *
     * @param configId 配置ID
     */
    public void deleteByConfigId(Long configId) {
        baseMapper.deleteByConfigId(configId);
    }

    /**
     * 转换为响应VO列表
     *
     * @param rules 规则实体列表
     * @param orgId 组织ID
     * @return 响应VO列表
     */
    public List<FollowerConfigRespVo.FollowerDirectRuleRespVo> convertToRuleRespList(List<FollowerDirectRule> rules, Long orgId) {
        if (rules == null || rules.isEmpty()) {
            return new ArrayList<>();
        }

        return rules.stream().map(rule -> {
            FollowerConfigRespVo.FollowerDirectRuleRespVo vo = new FollowerConfigRespVo.FollowerDirectRuleRespVo();
            vo.setId(rule.getId());
            vo.setPriority(rule.getPriority());
            vo.setTargetType(rule.getTargetType());

            // 解析被分配对象
            List<Long> targetIds = JSONUtil.toList(rule.getTargetIds(), Long.class);
            vo.setTargets(followerUserService.convertToTargetRespList(targetIds, rule.getTargetType(), orgId));

            // 解析跟单员
            List<Long> followerIds = JSONUtil.toList(rule.getFollowerIds(), Long.class);
            vo.setFollowers(followerUserService.convertToUserRespListByIds(followerIds, orgId));

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 检查并处理人员变更时的序号越界问题
     * 从 Redis 读取序号，越界则重置为0
     *
     * @param configId 配置ID
     * @param newSize  新的人员数量
     */
    public void checkAndResetAllocationIndex(Long configId, int newSize) {
        List<FollowerDirectRule> rules = getRulesByConfigId(configId);
        if (rules == null || rules.isEmpty()) {
            return;
        }

        for (FollowerDirectRule rule : rules) {
            List<Long> followerIds = JSONUtil.toList(rule.getFollowerIds(), Long.class);
            int currentSize = followerIds != null ? followerIds.size() : 0;

            // 从 Redis 读取序号
            String indexKey = RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_INDEX.getRealKey(
                    rule.getTenantId(), rule.getOrgId(), rule.getId());
            Object indexValue = RedisUtil.strGet(indexKey);
            if (indexValue != null) {
                int lastIndex = ((Number) indexValue).intValue();
                // 如果序号 >= 新列表长度，重置为0
                if (lastIndex >= currentSize) {
                    RedisUtil.strSet(indexKey, 0, RedisDataKeyEnum.FOLLOWER_DIRECT_RULE_INDEX.getExpire());
                    log.info("定向规则分配序号越界，已重置为0 ruleId={}", rule.getId());
                }
            }
        }
    }
}
