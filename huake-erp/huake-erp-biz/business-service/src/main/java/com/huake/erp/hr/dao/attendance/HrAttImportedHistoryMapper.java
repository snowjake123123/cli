package com.huake.erp.hr.dao.attendance;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.Date;
import java.util.List;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;

/**
 * 原生申请提交前读取当前员工的钉钉历史保护范围。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Mapper
public interface HrAttImportedHistoryMapper {
    /**
     * 判断整个区间是否存在已导入日结果或已通过钉钉申请。
     *
     * @param orgId 组织ID
     * @param employeeId 员工ID
     * @param from 区间开始，包含
     * @param to 区间结束，不包含
     * @return 是否命中保护
     */
    boolean existsHistory(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
            @Param("from") Date from, @Param("to") Date to);
    /**
     * 一次检查出差的全部实际行程，不按行程循环访问数据库。
     *
     * @param orgId 组织ID
     * @param employeeId 员工ID
     * @param segments 已保存行程
     * @return 任一行程是否命中历史保护
     */
    boolean existsTravelHistory(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId,
            @Param("segments") List<HrAttTravelSegment> segments);
}
