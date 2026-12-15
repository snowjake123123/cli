package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.dao.HrTalkOperateRecordMapper;
import com.huake.erp.hr.dao.HrTalkTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 面谈记录留存清理 服务实现类（GGXM-2771 重构 4g/B11：每日按租户留存年限物理删除到期任务及全部关联）
 *
 * <p>级联范围（B11）：任务、面谈记录、确认记录、附件、关联资料、**操作记录**（手动删除时操作记录保留，
 * 留存清理时一并删除）。起算点 = 任务创建时间。跑批无登录上下文，忽略租户拦截、租户条件显式传入。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkRetentionCleanService extends ServiceImpl<HrTalkTaskMapper, HrTalkTask> {

    /**
     * 单租户单批删除上限（分批物理删除，防大事务）
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 租户集合预载单批上限
     */
    private static final int TENANT_BATCH_SIZE = 500;

    @Resource
    private HrTalkTaskMapper hrTalkTaskMapper;

    @Resource
    private HrTalkOperateRecordMapper hrTalkOperateRecordMapper;

    @Resource
    private HrTalkRuleService hrTalkRuleService;

    @Resource
    private SysFileService sysFileService;

    /**
     * 留存清理入口（XXL-Job 调用）：逐租户按留存年限分批物理删除到期任务及全部关联
     *
     * @return 清理的任务总数
     */
    public int cleanExpired() {
        long start = System.currentTimeMillis();
        // 跑批无登录上下文：租户拦截器在读取非 @InterceptorIgnore 的单条/统计接口（如 getRetainYears）时会抛
        // "user credentials have expired"，故整段走租户忽略上下文（查询已显式传入 tenantId）。
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            // 1. 取存在任务的租户集合（去重）
            List<Long> tenantIds = listTenantIds();
            if (CollUtil.isEmpty(tenantIds)) {
                log.info("面谈留存清理结束: 无数据租户");
                return 0;
            }
            int cleaned = 0;
            // 2. 逐租户清理（单租户失败不影响其它租户）
            for (Long tenantId : tenantIds) {
                try {
                    cleaned += cleanForTenant(tenantId);
                } catch (Exception e) {
                    log.error("面谈留存清理租户处理失败, tenantId={}", tenantId, e);
                }
            }
            log.info("面谈留存清理结束: 租户数={}, 清理任务数={}, 耗时={}ms",
                    tenantIds.size(), cleaned, System.currentTimeMillis() - start);
            return cleaned;
        } finally {
            TenantIgnoreContext.setIgnore(previousTenantIgnore);
        }
    }

    /**
     * 取存在未删除任务的租户集合（跑批无登录上下文，显式忽略租户拦截）
     *
     * @return 租户id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    public List<Long> listTenantIds() {
        return hrTalkTaskMapper.listTalkTenantIds(TENANT_BATCH_SIZE);
    }

    /**
     * 单租户清理：读留存年限 → 分批取到期任务 → 物理级联删除（含操作记录与评论）
     */
    private int cleanForTenant(Long tenantId) {
        int retainYears = hrTalkRuleService.getRetainYears(tenantId);
        // 到期口径：create_time < NOW() - retain_years 年（按日历年回退，B11 起算点=任务创建时间）
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.YEAR, -retainYears);
        Date deadline = calendar.getTime();
        int cleaned = 0;
        while (true) {
            List<Long> expiredIds = hrTalkTaskMapper.listRetentionExpiredIds(tenantId, deadline, BATCH_SIZE);
            if (CollUtil.isEmpty(expiredIds)) {
                break;
            }
            physicalCascadeDelete(expiredIds);
            cleaned += expiredIds.size();
            // 兜底：单批全删后仍查到同批数据则跳出，防死循环（正常情况下物理删除后不会再命中）
            if (expiredIds.size() < BATCH_SIZE) {
                break;
            }
        }
        if (cleaned > 0) {
            log.info("面谈留存清理租户完成, tenantId={}, retainYears={}, cleaned={}", tenantId, retainYears, cleaned);
        }
        return cleaned;
    }

    /**
     * 物理级联删除（含操作记录与评论，B11；保留已发送消息）。
     * 生成记录保留；同次提交不重复生成，撤回再提交仍按新提交时刻及未完成任务判定。
     */
    private void physicalCascadeDelete(List<Long> ids) {
        hrTalkTaskMapper.physicalDeleteAttendees(ids);
        hrTalkTaskMapper.physicalDeleteRelations(ids);
        hrTalkTaskMapper.physicalDeleteSignRecords(ids);
        hrTalkTaskMapper.physicalDeleteComments(ids);
        hrTalkOperateRecordMapper.physicalDeleteByTalkIds(ids);
        sysFileService.deleteFileByObjIds(ids);
        hrTalkTaskMapper.physicalDeleteTasks(ids);
    }
}
