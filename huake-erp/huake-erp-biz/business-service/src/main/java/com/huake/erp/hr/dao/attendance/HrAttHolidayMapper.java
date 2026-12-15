package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttHoliday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidayPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayOverlapRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 行政考勤节假日 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttHolidayMapper extends BaseMapper<HrAttHoliday> {

    /**
     * 分页查询节假日（仅当前生效版本行，按开始日期倒序、法定在前）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttHolidayPageRespVo> selectHolidayPage(Page<HrAttHolidayPageRespVo> page,
                                                   @Param("reqVo") HrAttHolidayPageReqVo reqVo);

    /**
     * 统计同年度同名节假日（唯一性校验）。
     *
     * @param orgId       组织ID
     * @param year        年份
     * @param holidayName 节日名称
     * @param excludeId   排除的节假日ID，可为 null
     * @return 命中数量
     */
    int countSameNameOfYear(@Param("orgId") Long orgId, @Param("year") Integer year,
                            @Param("holidayName") String holidayName,
                            @Param("excludeId") Long excludeId);

    /**
     * 查询与给定区间存在闭区间重叠的节假日（启用/停用一视同仁）。
     *
     * <p>显式声明忽略租户：法定生成跑在无登录上下文的定时任务里；租户隔离由入参 org_id 承担
     * （组织与租户一一归属，条件中已显式携带）。</p>
     *
     * @param orgId      组织ID
     * @param startDate  开始日期
     * @param endDate    结束日期
     * @param excludeId  排除的节假日ID，可为 null
     * @return 冲突节假日及重叠区间，无冲突返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    HrAttHolidayOverlapRespVo selectOverlap(@Param("orgId") Long orgId,
                                            @Param("startDate") Date startDate,
                                            @Param("endDate") Date endDate,
                                            @Param("excludeId") Long excludeId);

    /**
     * 锁定组织主记录，串行化同组织手动保存、启停及年度生成，防止日期校验并发穿透。
     *
     * @param orgId 可信组织ID
     * @return 组织所属租户ID，组织不存在时为空
     */
    @InterceptorIgnore(tenantLine = "true")
    Long lockGenerationOrg(@Param("orgId") Long orgId);

    /**
     * 一次读取组织全部节假日，供年度计划名称与区间校验使用，包含手动及停用记录。
     *
     * @param orgId 可信组织ID
     * @return 已有节假日，不依赖登录态租户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttHoliday> selectGenerationHolidays(@Param("orgId") Long orgId);

    /**
     * 一次读取组织节假日日期明细及名称，供生成幂等比较和跨记录日期冲突校验使用。
     *
     * @param orgId 可信组织ID
     * @return 已保存的日期及性质，不依赖登录态租户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttHolidayDate> selectGenerationDates(@Param("orgId") Long orgId);

    /**
     * 批量新增通过完整年度校验的法定节假日，父主键已为明细关联预分配。
     *
     * @param rows 非空新增记录，显式包含可信租户组织
     * @return 插入行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertHolidays(@Param("rows") List<HrAttHoliday> rows);

    /**
     * 一次写入法定生成的完整明细，显式使用业务日期类型处理器绑定SQL DATE。
     *
     * @param rows 非空完整日期明细，主键及可信组织租户已确定
     * @return 插入条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertGenerationDates(@Param("rows") List<HrAttHolidayDate> rows);

    /**
     * 批量修订未开始的法定记录，仅改名称、日期及修改审计，保留启停状态与版本号。
     *
     * @param orgId 可信组织ID
     * @param rows 非空更新记录
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateHolidays(@Param("orgId") Long orgId, @Param("rows") List<HrAttHoliday> rows);

    /**
     * 批量移除本次修订记录的旧明细，由同事务随后写入完整新日期。
     *
     * @param orgId 可信组织ID
     * @param holidayIds 非空已修订主记录ID集合
     * @return 删除明细条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteGenerationDates(@Param("orgId") Long orgId, @Param("holidayIds") List<Long> holidayIds);
}
