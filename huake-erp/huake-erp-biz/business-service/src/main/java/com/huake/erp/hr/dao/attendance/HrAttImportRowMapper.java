package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportRowRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateDayRespVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportConflictTarget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.time.LocalDate;

/**
 * 考勤导入来源行 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttImportRowMapper extends BaseMapper<HrAttImportRow> {
    /**
     * 按消费分片批量查询审批编号占用，比较口径由数据库列排序规则决定。
     *
     * @param orgId 当前组织
     * @param rowIds 实际待处理来源行
     * @return 来源行与占号申请，不限定状态或来源
     */
    List<HrAttImportConflictTarget> selectBillCodeOwners(@Param("orgId") Long orgId,
                                                       @Param("rowIds") List<Long> rowIds);

    /**
     * 一条SQL新增一片来源行，保留已完成的人员映射及解析结果。
     *
     * @param list 来源行，使用list集合参数以复用MyBatis-Plus主键生成
     * @return 新增行数
     */
    int insertRows(@Param("list") List<HrAttImportRow> list);

    /**
     * 一条SQL回写一片来源行的映射和冲突处理结果，显式支持清空字段。
     *
     * @param list 已校验的来源行
     * @return 更新行数
     */
    int updateRows(@Param("list") List<HrAttImportRow> list);

    /**
     * 定向标记仍未完成的失败或异常来源，不读取或回写来源JSON，不覆盖已完成结果。
     *
     * @param row 来源身份、处理结果、操作人与时间
     * @return 本次标记行数；已完成时为0
     */
    int markPendingResult(@Param("row") HrAttImportRow row);

    /**
     * 按文件、行号、ID游标批量读取完整待处理行，避免消费阶段逐行回表。
     *
     * @param batchId 已授权批次
     * @param orgId 当前组织
     * @param cursor 上片最后一行，首片为空
     * @param limit 每片条数
     * @return 完整来源行
     */
    List<HrAttImportRow> selectPendingCursor(@Param("batchId") Long batchId, @Param("orgId") Long orgId,
            @Param("cursor") HrAttImportRow cursor, @Param("limit") Integer limit);

    /**
     * 按员工和审批编号读取全批待处理出差行程，避免同一审批组被500行分片截断。
     *
     * @param batchId 已授权批次
     * @param orgId 当前组织
     * @param employeeId 已匹配员工档案ID
     * @param businessCode 来源审批编号
     * @return 按行程时间、文件和来源行号排序的完整待处理组
     */
    List<HrAttImportRow> selectPendingTravelGroup(@Param("batchId") Long batchId, @Param("orgId") Long orgId,
            @Param("employeeId") Long employeeId, @Param("businessCode") String businessCode);

    /**
     * 聚合最终行结果，避免收尾时加载整批来源原文。
     *
     * @param batchId 已授权批次
     * @param orgId 当前组织
     * @return 总行数及四类最终结果计数
     */
    HrAttImportBatch selectResultCounts(@Param("batchId") Long batchId, @Param("orgId") Long orgId);

    /**
     * 按游标读取失败和异常报告所需字段，不读取标准化JSON。
     *
     * @param batchId 已授权批次
     * @param orgId 当前组织
     * @param cursor 上片最后一行，首片为空
     * @param limit 每片条数
     * @return 报告来源行
     */
    List<HrAttImportRow> selectReportCursor(@Param("batchId") Long batchId, @Param("orgId") Long orgId,
            @Param("cursor") HrAttImportRow cursor, @Param("limit") Integer limit);

    /**
     * 只读取汇总页需要的非成功行展示字段，不加载来源大JSON。
     *
     * @param batchId 当前批次ID
     * @return 最多100条问题行
     */
    List<HrAttImportRowRespVo> selectProblemRows(@Param("batchId") Long batchId);

    /**
     * 批量读取来源行对应的冲突目标，写入前可限定一行复核。
     *
     * @param batchId 批次ID
     * @param attendanceType 导入类型
     * @param orgId 组织ID
     * @param rowId 可空的来源行ID
     * @return 有序冲突集合
     */
    List<HrAttImportConflictTarget> selectConflictTargets(@Param("batchId") Long batchId,
            @Param("attendanceType") Integer attendanceType, @Param("orgId") Long orgId, @Param("rowId") Long rowId);

    /**
     * 按日期聚合组织原生和管理员日结果，不查询打卡或申请。
     *
     * @param orgId 组织ID
     * @param from 包含的开始日
     * @param to 包含的结束日
     * @return 业务日期和原生日结果条数
     */
    List<HrAttImportDateDayRespVo> selectNativeDayCounts(@Param("orgId") Long orgId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 消费锁内只判定区间是否存在原生日结果，不按日期聚合计数。
     *
     * @param orgId 当前组织
     * @param from 首个业务日，包含
     * @param to 最后业务日，包含
     * @return 是否命中组织原生或管理员日结果
     */
    boolean existsNativeDay(@Param("orgId") Long orgId, @Param("from") LocalDate from, @Param("to") LocalDate to);
    /**
     * 按当前页申请ID读取当前归属批次的成功来源快照，不复用已覆盖的旧批次原文。
     *
     * @param orgId 组织ID
     * @param ids 申请ID
     * @return 目标ID与来源JSON
     */
    List<HrAttImportRow> selectApplicationSnapshots(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    /**
     * 按已授权日结果ID，批量读取当前来源批次中成功落账的每日统计。
     *
     * @param orgId 当前组织ID
     * @param ids 已授权的钉钉日结果ID
     * @return 当前来源行目标ID和标准化JSON，不包含旧批次或四类申请
     */
    List<HrAttImportRow> selectDailySnapshots(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);
}
