package com.huake.erp.hr.dao.attendance;

import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmChangeDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 按当前来源批次批量物理删除外部历史，保留原生数据及其他批次覆盖后的数据。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Mapper
public interface HrAttImportDeleteMapper {
    /**
     * 按主键顺序锁定当前组织批次，只读取删除准入所需字段。
     *
     * @param orgId 当前组织
     * @param batchIds 非空去重批次ID
     * @return 已锁定的可见批次，调用方校验数量和状态
     */
    List<HrAttImportBatch> selectBatchesForUpdate(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 批量锁定本次涉及的历史用户，保持先用户行锁、再员工日锁的原有顺序。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 已锁定的用户ID，物理已删除用户不返回
     */
    List<Long> lockUsers(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 查询当前仍归属选中批次的外部日结果身份，不依赖来源行的历史targetId。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 待保护和清缓存的员工业务日
     */
    List<HrAttDayResult> selectResults(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 查询本批次所有外部申请ID，含被后续申请覆盖而失效的历史申请。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 用于副表批量删除的申请ID
     */
    List<Long> selectApplyIds(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 以当前归属日结果定位节点，仅删除钉钉来源节点。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 删除节点数
     */
    int deleteNodes(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 删除本批次外部打卡事实，包含已失效事实。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 删除事实数
     */
    int deleteEvents(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 批量删除已复核外部申请的请假副表。
     *
     * @param orgId 当前组织
     * @param applyIds 非空服务端查询的申请ID
     * @return 删除明细数
     */
    int deleteLeaves(@Param("orgId") Long orgId, @Param("applyIds") List<Long> applyIds);

    /**
     * 批量删除已复核外部申请的外出副表。
     *
     * @param orgId 当前组织
     * @param applyIds 非空服务端查询的申请ID
     * @return 删除明细数
     */
    int deleteOuts(@Param("orgId") Long orgId, @Param("applyIds") List<Long> applyIds);

    /**
     * 批量删除已复核外部申请的出差行程。
     *
     * @param orgId 当前组织
     * @param applyIds 非空服务端查询的申请ID
     * @return 删除行程数
     */
    int deleteTravelSegments(@Param("orgId") Long orgId, @Param("applyIds") List<Long> applyIds);

    /**
     * 批量删除已复核外部申请的出差副表。
     *
     * @param orgId 当前组织
     * @param applyIds 非空服务端查询的申请ID
     * @return 删除明细数
     */
    int deleteTravels(@Param("orgId") Long orgId, @Param("applyIds") List<Long> applyIds);

    /**
     * 批量删除已复核外部申请的加班副表，不处理额度。
     *
     * @param orgId 当前组织
     * @param applyIds 非空服务端查询的申请ID
     * @return 删除明细数
     */
    int deleteOvertimes(@Param("orgId") Long orgId, @Param("applyIds") List<Long> applyIds);

    /**
     * 删除当前仍归属本批次的外部申请主表。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 删除申请数
     */
    int deleteApplies(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 节点删除后删除当前归属日结果，不恢复被覆盖的旧结果。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 删除日结果数
     */
    int deleteResults(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 最后删除仍处于5/6/7的批次，调用方核对删除数量。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 删除批次数
     */
    int deleteBatches(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 一次查询日结果或四类申请删除将影响的当前已发送考勤确认版本，按自然月范围匹配。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @return 待预生成变化主键的确认版本身份
     */
    List<HrAttConfirmChangeDto> selectConfirmChanges(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    /**
     * 按人员月批量记录删除变化，仅匹配仍为原发送版本的确认单。
     *
     * @param orgId 当前组织
     * @param batchIds 已校验批次ID
     * @param changes 非空且已预生成主键的变化身份
     * @param tenantId 当前租户，INSERT已显式写入租户列时插件不会处理SELECT，故显式限定
     * @return 新增变化数
     */
    int insertConfirmChanges(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds,
                             @Param("changes") List<HrAttConfirmChangeDto> changes, @Param("tenantId") Long tenantId);

    /**
     * 仅对实际写入且仍是同发送快照的确认单设置自动撤回待处理。
     *
     * @param orgId 当前组织
     * @param changes 非空变化身份
     * @return 更新确认单数
     */
    int markConfirmPending(@Param("orgId") Long orgId, @Param("changes") List<HrAttConfirmChangeDto> changes);
}
