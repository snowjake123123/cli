package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.service.attendance.internal.model.HrAttLateArrivalAllowance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * 员工业务日打卡节点 Mapper。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Mapper
public interface HrAttDayNodeMapper extends BaseMapper<HrAttDayNode> {
    /**
     * 批量写回节点结果，显式支持将证据和实际时间清空。
     *
     * @param nodes 待更新节点
     * @return 更新行数
     */
    int updateNodes(@Param("nodes") List<HrAttDayNode> nodes);

    /**
     * 批量按前一业务日的最后班次下班节点及冻结规则取得晚走额度。
     *
     * @param orgId 组织 ID
     * @param day 前一业务日
     * @param userIds 非空用户集合
     * @return 各用户命中的额度
     */
    List<HrAttLateArrivalAllowance> selectLateArrivalAllowances(@Param("orgId") Long orgId, @Param("day") LocalDate day,
                                                               @Param("userIds") Collection<Long> userIds);

}
