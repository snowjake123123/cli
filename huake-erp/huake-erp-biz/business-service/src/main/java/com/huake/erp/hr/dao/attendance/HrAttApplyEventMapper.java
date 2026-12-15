package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttApplyEvent;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventOrgDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考勤申请可靠事件 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttApplyEventMapper extends BaseMapper<HrAttApplyEvent> {

    /**
     * 跨租户扫描仍有待处理事件的组织分布，供兜底调度逐组织恢复上下文使用。
     *
     * <p>调度线程无用户上下文，租户拦截器取不到租户，必须忽略租户条件；
     * 结果仅为租户与组织定位信息，组织内数据隔离由后续逐组织处理保证。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttApplyEventOrgDto> selectPendingEventOrgs();

    /**
     * 查询当前租户组织到期或租约失效的事件。
     */
    List<HrAttApplyEvent> selectDue(@Param("orgId") Long orgId, @Param("limit") Integer limit);

    /**
     * 抢占事件租约，返回1表示本次抢占成功。
     */
    int claim(@Param("id") Long id, @Param("now") java.util.Date now);

    /**
     * 标记事件成功。
     */
    int markSuccess(@Param("id") Long id, @Param("finishedTime") java.util.Date finishedTime);

    /**
     * 标记事件失败并安排下一次重试。
     */
    int markRetry(@Param("id") Long id, @Param("retryTimes") Integer retryTimes,
                  @Param("nextRetryTime") java.util.Date nextRetryTime,
                  @Param("lastError") String lastError, @Param("eventStatus") Integer eventStatus);
}
