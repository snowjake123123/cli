package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 优先从人员日权威目标解析归属，今天缺记录时只读解析生效范围，管理编辑不提前生效。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttScopeResolver {

    @Resource
    private HrAttDayConfigService dayConfigService;

    /**
     * 解析当前业务日归属，不使用跨日或管理编辑缓存。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 当天权威归属
     */
    public HrAttScopeOwnerVo resolveOne(Long orgId, Long userId) {
        return resolveFromDatabase(orgId, userId);
    }

    /**
     * 清理旧版本缓存；新运行归属直接读取持续日目标。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param userIds  用户集合
     */
    public void evict(Long tenantId, Long orgId, Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        try {
            RedisUtil.strDelByKeys(userIds.stream().map(id ->
                    "jh_erp:ten:" + tenantId + ":org:" + orgId + ":hr_att:scope:user:" + id).toList());
        } catch (RuntimeException exception) {
            log.warn("清理旧考勤归属缓存失败，orgId={}", orgId, exception);
        }
    }

    /**
     * 已有当前日目标优先，缺行时只读解析冻结范围，不展开最新管理部门范围。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 唯一归属，可明确未归组
     */
    public HrAttScopeOwnerVo resolveFromDatabase(Long orgId, Long userId) {
        return dayConfigService.load(orgId, userId, new Date(), false).getOwner();
    }

    /**
     * 批量读取当前日归属，补充可唯一解析的缺行人员；冲突不伪造未归组。
     *
     * @param orgId   组织ID
     * @param userIds 人员集合
     * @return 用户到实际归属的映射
     */
    public Map<Long, HrAttScopeOwnerVo> resolveBatch(Long orgId, Collection<Long> userIds) {
        return dayConfigService.loadBatch(orgId, userIds, new Date()).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getOwner()));
    }
}
