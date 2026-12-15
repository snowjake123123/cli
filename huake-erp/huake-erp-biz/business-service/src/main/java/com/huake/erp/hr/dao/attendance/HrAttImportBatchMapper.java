package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportBatchRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 考勤导入批次 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttImportBatchMapper extends BaseMapper<HrAttImportBatch> {
    Page<HrAttImportBatchRespVo> selectBatchPage(Page<HrAttImportBatchRespVo> page,
                                                  @Param("reqVo") HrAttImportBatchPageReqVo reqVo);

    /**
     * 按预期状态原子抢占待执行批次。
     *
     * @param batch 待更新批次
     * @param expectedStatus 预期原状态
     * @return 影响行数
     */
    int startImport(@Param("batch") HrAttImportBatch batch,
                    @Param("expectedStatus") Integer expectedStatus);

    /**
     * 只更新导入完成状态和最终计数，不覆盖其他批次字段。
     *
     * @param batch 最终状态、结果计数及操作时间
     * @return 从导入中切换至完成的行数
     */
    int finishImport(@Param("batch") HrAttImportBatch batch);

    /**
     * 无用户任务按主键游标发现过期未确认暂存，只返回租户、组织和主键。
     *
     * @param lastId 上一片最后主键
     * @param cutoff 固定过期截止时间
     * @param limit 单片数量
     * @return 待锁内复核的候选身份
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttImportBatch> selectExpiredDrafts(@Param("lastId") Long lastId, @Param("cutoff") Date cutoff,
                                              @Param("limit") int limit);

    /**
     * 与确认/保存共用批次行锁，并按显式租户组织再次复核过期条件。
     *
     * @param batch 候选身份
     * @param cutoff 固定截止时间
     * @return 仍可清理的主键；状态或活动时间变化时为空
     */
    @InterceptorIgnore(tenantLine = "true")
    Long lockExpiredDraft(@Param("batch") HrAttImportBatch batch, @Param("cutoff") Date cutoff);

    /**
     * 子项清理后删除仍满足条件的主记录，状态7及已确认记录始终排除。
     *
     * @param batch 已锁定身份
     * @param cutoff 固定截止时间
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteExpiredDraft(@Param("batch") HrAttImportBatch batch, @Param("cutoff") Date cutoff);
}
