package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttFieldPunchApply;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.vo.resp.attendance.HrAttFieldPunchApplyDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface HrAttFieldPunchApplyMapper extends BaseMapper<HrAttFieldPunchApply> {

    /** 复核提交目标及预期旧事实，只返回节点 ID 和当前证据 ID。 */
    HrAttDayNode selectApprovalTarget(@Param("eventId") Long eventId);

    HrAttFieldPunchApplyDetailRespVo selectVisibleDetail(@Param("id") Long id,
            @Param("tenantId") Long tenantId, @Param("orgId") Long orgId, @Param("userId") Long userId,
            @Param("billType") Integer billType);

    List<HrAttPunchEvent> selectPendingEvents(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
            @Param("userId") Long userId, @Param("days") List<LocalDate> days, @Param("pendingStatus") Integer pendingStatus);

    /** 读取人员全部审批中的外勤事实，仅含主键，供改为免打卡时取消。 */
    List<HrAttPunchEvent> selectUserPendingEvents(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                                  @Param("userId") Long userId, @Param("pendingStatus") Integer pendingStatus);
}
