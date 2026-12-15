package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * 行政考勤节假日日期明细 Mapper。
 *
 * <p>下方显式声明忽略租户的方法供法定生成任务使用（无登录上下文）；租户隔离由入参
 * org_id 承担，写入时 tenant_id 由入参实体显式携带，不依赖租户拦截器补全。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttHolidayDateMapper extends BaseMapper<HrAttHolidayDate> {

    /**
     * 按节假日版本行 + 日期性质查询日期明细（升序）。
     *
     * @param holidayId 版本行ID
     * @param orgId     组织ID
     * @param dateKind  日期性质：1节假日 2调休上班日 3休息日，传 null 查全部
     * @return 日期明细列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttHolidayDate> selectByHolidayIdAndKind(@Param("holidayId") Long holidayId,
                                                    @Param("orgId") Long orgId,
                                                    @Param("dateKind") Integer dateKind);

    /**
     * 删除节假日版本行的全部日期明细（物理删除）。
     *
     * @param holidayId 版本行ID
     * @param orgId     组织ID
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByHolidayId(@Param("holidayId") Long holidayId, @Param("orgId") Long orgId);

    /**
     * 批量新增日期明细。
     *
     * <p>id 需调用方显式生成（手写 SQL 不触发 MP 的主键填充）。</p>
     *
     * @param list 日期明细集合
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertBatch(@Param("list") List<HrAttHolidayDate> list);

    /**
     * 批量读取指定业务日的当前有效公共日历，不将历年数据复制到组版本。
     * 调休上班日按日期明细匹配，不受节假日主表放假起止范围限制。
     *
     * @param orgId 组织ID
     * @param days  业务日期集合
     * @return 日期明细
     */
    List<HrAttHolidayDate> selectEffectiveDates(@Param("orgId") Long orgId,
                                                @Param("days") Collection<LocalDate> days);
}
