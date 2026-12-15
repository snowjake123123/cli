package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttDeviceBind;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceBindPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttDeviceBindPageRespVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 行政考勤设备绑定 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttDeviceBindMapper extends BaseMapper<HrAttDeviceBind> {

    /**
     * 分页查询设备绑定列表（含员工姓名与在职状态）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttDeviceBindPageRespVo> selectDevicePage(Page<HrAttDeviceBindPageRespVo> page,
                                                     @Param("reqVo") HrAttDeviceBindPageReqVo reqVo);

    /**
     * 用户在组织内唯一关联员工时返回员工ID，多条或没有档案时返回空。
     *
     * @param orgId 组织ID
     * @param userId 用户ID
     * @return 唯一员工ID
     */
    Long selectUniqueEmployeeId(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 从内部禁用事件的全局用户ID取得真实租户组织，允许同批跨组织处理。
     *
     * @param userIds 已禁用的组织用户ID
     * @return 当前仍禁用的用户身份
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectDisabledUsers(@Param("userIds") Collection<Long> userIds);

    /**
     * 批量读取已离职员工关联账号，兼容绑定记录仍关联原账号的情况。
     *
     * @param tenantId 事件的可信租户ID
     * @param orgId 事件的可信组织ID
     * @param employeeIds 已变更状态的员工档案ID
     * @return 应失效绑定的用户身份
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectResignedUsers(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                     @Param("employeeIds") Collection<Long> employeeIds);

    /**
     * 按可信身份集合一次失效有效绑定，保留历史证据。
     *
     * @param users 服务端核对的租户、组织和用户身份
     * @return 本次失效数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int expireUsers(@Param("users") List<SysUser> users);

    /**
     * 锁内读取最新绑定资格，禁止离职或禁用后的后置任务重新建立绑定。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param userId 组织用户ID
     * @param employeeId 打卡事实关联员工ID，可空
     * @return 符合绑定资格的用户数，0或1
     */
    int selectBindingEligibility(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                 @Param("userId") Long userId, @Param("employeeId") Long employeeId);

    /**
     * 查询解绑日志所需员工姓名与脱敏设备摘要。
     */
    HrAttDeviceBind selectDeviceForLog(@Param("id") Long id, @Param("orgId") Long orgId);
}
