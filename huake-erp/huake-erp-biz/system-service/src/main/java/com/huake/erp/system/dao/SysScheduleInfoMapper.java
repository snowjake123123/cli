package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.vo.req.CustomerSysScheduleReqVo;
import com.huake.erp.model.system.vo.req.SysScheduleInfoUnCompleteVo;
import com.huake.erp.model.system.vo.resp.CustomerSysScheduleVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 日程信息信息表(SysScheduleInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-17
 */
@Mapper
public interface SysScheduleInfoMapper extends BaseMapper<SysScheduleInfo> {

    /**
     * 通过ID查询单条数据
     * ·
     *
     * @param scheduleId 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    SysScheduleInfo queryById(Long scheduleId);

    /**
     * 查询指定日程下执行实例的时间。
     *
     * @param scheduleId 日程 ID
     * @param executeId 执行实例 ID
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @return 执行时间，不属于该日程时返回空
     */
    @InterceptorIgnore(tenantLine = "true")
    Date selectExecuteTime(@Param("scheduleId") Long scheduleId,
                           @Param("executeId") Long executeId,
                           @Param("orgId") Long orgId,
                           @Param("tenantId") Long tenantId);

    /**
     * 通过ID查询单条数据
     *
     * @param scheduleIdList 主键
     * @return 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysScheduleInfo> queryByIdList(@Param("scheduleIdList") List<Long> scheduleIdList);


    /**
     * 查询分页数据
     *
     * @param userId    用户id
     * @param orgId     组织id
     * @param startDate 开始日期
     * @param endDate   截至日期
     * @return 对象列表
     */
    List<SysScheduleInfo> getList(@Param("userId") Long userId,
                                  @Param("orgId") Long orgId,
                                  @Param("startDate") Date startDate,
                                  @Param("endDate") Date endDate);


    /**
     * 查询所有租户 未删除、执行中、开启了提醒 并且 截至日期大于等于今天的所有日程
     *
     * @return #{@link SysScheduleInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysScheduleInfo> getExecuteSchedule();

    /**
     * 客户日程分页查询 按数据权限过滤
     *
     * @param pageVo 请求vo
     * @return #{@link CustomerSysScheduleVo}
     */
    @DataScope(tableAlias = "ssu", tableColumn = "user_id")
    Page<CustomerSysScheduleVo> customerSysSchedulePage(IPage<CustomerSysScheduleReqVo> page, @Param("record") CustomerSysScheduleReqVo pageVo);

    @InterceptorIgnore(tenantLine = "true")
    SysScheduleInfo selectTargetInfoByScheduleId(@Param("scheduleId") Long scheduleId);

    Long getScheduleCount(@Param("record") CustomerSysScheduleReqVo pageVo);

    /**
     * 获取未完成的日程
     *
     * @param scheduleInfoUnCompleteVo 查询条件
     * @return #{@link SysScheduleInfo}
     */
    List<SysScheduleInfo> selectIncompleteSchedule(@Param("scheduleInfoUnCompleteVo") SysScheduleInfoUnCompleteVo scheduleInfoUnCompleteVo);
}

