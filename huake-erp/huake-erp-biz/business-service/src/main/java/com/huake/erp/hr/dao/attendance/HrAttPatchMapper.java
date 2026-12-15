package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchNodeRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.time.LocalDate;

/**
 * 补卡申请 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttPatchMapper extends BaseMapper<HrAttPatch> {

    /**
     * 查询指定业务日下可发起补卡的异常节点。
     *
     * <p>SQL 层只做廉价过滤：排除已被有效补卡占位、免打卡、外勤审批中、管理员已调整
     * 以及结果未定的节点。补卡类型白名单与迟到早退时长阈值依赖考勤组配置，
     * 由服务层在内存中判定。</p>
     *
     * @param tenantId      租户ID
     * @param orgId         组织ID
     * @param userId        组织用户ID
     * @param targetDate    补卡目标业务日期
     * @return 可补节点列表，按节点顺序升序
     */
    List<HrAttPatchNodeRespVo> listPatchableNodes(@Param("tenantId") Long tenantId,
                                                  @Param("orgId") Long orgId,
                                                  @Param("userId") Long userId,
                                                  @Param("targetDate") Date targetDate,
                                                  @Param("excludeApplyId") Long excludeApplyId);

    /**
     * 批量查询受影响业务日上的审批中补卡目标。
     *
     * @param orgId 组织 ID
     * @param userId 员工用户 ID
     * @param dates 非空业务日集合
     * @return 审批中补卡明细
     */
    List<HrAttPatch> listApprovingTargets(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                        @Param("dates") List<LocalDate> dates);

    /**
     * 查询与目标业务日班次范围相交、取消尚未完成结果重算的申请。
     *
     * @param orgId 组织 ID
     * @param userId 员工用户 ID
     * @param start 目标业务日起点
     * @param end 查询结束时间，覆盖跨夜班次
     * @return 待取消申请
     */
    List<HrAttApply> listPendingCancellations(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                             @Param("start") Date start, @Param("end") Date end);
}
