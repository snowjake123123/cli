package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalance;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.hr.vo.req.attendance.HrAttBalancePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceRecordPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalancePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceRecordPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceRemainVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤假期余额批次 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-09
 */
@Mapper
public interface HrAttLeaveBalanceMapper extends BaseMapper<HrAttLeaveBalance> {

    /**
     * 锁定可用余额批次，按到期日优先顺序返回。
     *
     * @param orgId       组织ID
     * @param userId      组织用户ID
     * @param leaveTypeId 假期类型ID
     * @return 已加行锁的余额批次
     */
    List<HrAttLeaveBalance> selectAvailableForUpdate(@Param("orgId") Long orgId,
                                                     @Param("userId") Long userId,
                                                     @Param("leaveTypeId") Long leaveTypeId);

    /**
     * 锁定员工指定假期的全部有效批次（含手动调减形成的负数量批次），按到期日优先顺序返回。
     *
     * <p>供后台调减、批次修改、撤回在员工锁内按带符号净额校验；无档案历史账号沿用余额归属口径。</p>
     *
     * @param orgId       组织ID
     * @param employeeId  员工档案ID
     * @param leaveTypeId 假期类型ID
     * @return 已加行锁的余额批次
     */
    List<HrAttLeaveBalance> selectActiveForUpdate(@Param("orgId") Long orgId,
                                                  @Param("employeeId") Long employeeId,
                                                  @Param("leaveTypeId") Long leaveTypeId);

    /**
     * 分页查询发放记录（行=发放批次，姓名实时关联员工表，假期名取当前设置）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttBalanceRecordPageRespVo> selectRecordPage(Page<HrAttBalanceRecordPageRespVo> page,
                                                        @Param("reqVo") HrAttBalanceRecordPageReqVo reqVo);

    /**
     * 分页查询余额页员工行（在职员工，含入职日期、首次工作时间、主部门）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件（含组织ID与假期漏斗）
     * @return 员工行分页
     */
    Page<HrAttBalancePageRespVo> selectBalanceUserPage(Page<HrAttBalancePageRespVo> page,
                                                       @Param("reqVo") HrAttBalancePageReqVo reqVo);

    /**
     * 按用户集合聚合各假期剩余数量（仅生效中批次，先到期优先扣减的数据基础）。
     *
     * @param orgId        组织ID
     * @param userIds      用户ID列表
     * @param leaveTypeIds 假期类型ID列表，空=全部
     * @return 用户×假期剩余数量聚合行
     */
    List<HrAttBalanceRemainVo> selectRemainByUserIds(@Param("orgId") Long orgId,
                                                     @Param("userIds") List<Long> userIds,
                                                     @Param("leaveTypeIds") List<Long> leaveTypeIds);

    /**
     * 按员工档案集合批量聚合当前可用余额，包括发放时尚未关联用户的批次。
     *
     * @param orgId 组织ID
     * @param employeeIds 员工档案ID集合
     * @param leaveTypeIds 假期类型ID集合，空为全部
     * @return 员工与假期维度的余额
     */
    List<HrAttBalanceRemainVo> selectRemainByEmployeeIds(@Param("orgId") Long orgId,
                                                       @Param("employeeIds") List<Long> employeeIds,
                                                       @Param("leaveTypeIds") List<Long> leaveTypeIds);

    /**
     * 跨租户查询需要发放或处理已有余额的组织，供日终任务安装组织上下文。
     *
     * @return 租户、组织组合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttLeaveBalance> selectBalanceJobOrgs();

    /**
     * 加载组织在职员工（含入职日期、首次工作时间、性别、主部门与角色ID集合），发放圈人数据源。
     *
     * @param orgId 组织ID
     * @param userId 组织用户ID，空时不按用户过滤
     * @param employeeId 员工档案ID，空时不按员工过滤
     * @return 员工行列表
     */
    List<HrAttGrantEmployeeDto> selectGrantEmployees(@Param("orgId") Long orgId,
                                                    @Param("userId") Long userId,
                                                    @Param("employeeId") Long employeeId);

    /**
     * 加载请假规则校验所需的组织用户事实。
     *
     * <p>启用账号即使未关联员工档案也会返回；入职、转正等资格校验再根据员工档案是否存在决定。</p>
     *
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 请假规则员工投影
     */
    HrAttGrantEmployeeDto selectLeaveRuleEmployee(@Param("orgId") Long orgId,
                                                   @Param("userId") Long userId);

    /**
     * 批量加载指定组织用户的员工状态、资格日期与适用范围字段。
     *
     * @param orgId  组织ID
     * @param userIds 组织用户ID集合
     * @return 员工投影
     */
    List<HrAttGrantEmployeeDto> selectGrantEmployeesByUserIds(@Param("orgId") Long orgId,
                                                               @Param("userIds") List<Long> userIds);

    /**
     * 查询员工余额详情头部，按员工档案ID定位。
     *
     * @param orgId  组织ID
     * @param employeeId 员工档案ID
     * @return 详情头部，员工不存在时为空
     */
    HrAttBalanceDetailRespVo selectBalanceUserDetail(@Param("orgId") Long orgId,
                                                     @Param("employeeId") Long employeeId);

    /**
     * 查询该员工存在余额批次事实的假期类型集合（含已停用假期，用于详情页签）。
     *
     * @param orgId  组织ID
     * @param employeeId 员工档案ID，有值时按员工归属查询
     * @return 假期类型ID列表
     */
    List<Long> selectBalanceLeaveTypeIds(@Param("orgId") Long orgId, @Param("employeeId") Long employeeId);
}
