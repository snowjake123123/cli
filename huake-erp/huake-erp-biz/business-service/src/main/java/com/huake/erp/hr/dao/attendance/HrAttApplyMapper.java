package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchApplicationRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 考勤申请公共主表 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttApplyMapper extends BaseMapper<HrAttApply> {

    /**
     * 完整替换仍生效的钉钉申请，显式清空旧快照，保留原主键和创建记录。
     *
     * @param apply 本次来源主表值
     * @return 覆盖行数，非1时由行事务回滚
     */
    int overwriteImported(@Param("apply") HrAttApply apply);

    /**
     * 唯一键冲突回滚后查询实际占号方，不限制业务状态。
     *
     * @param orgId 当前组织
     * @param billCode 来源审批编号
     * @return 占号申请的身份与来源，未找到为空
     */
    HrAttApply selectBillCodeOwner(@Param("orgId") Long orgId, @Param("billCode") String billCode);

    /**
     * 查询当前用户可操作的申请。申请组以 user_id 作为业务主体，避免通过可空 employee_id
     * 进行权限判断。
     *
     * @param id     申请ID
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 申请记录
     */
    HrAttApply selectOwnedByUser(@Param("id") Long id, @Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 在申请生命周期写操作前锁定当前用户的申请行，串行化重复提交、撤回和取消。
     *
     * @param id     申请ID
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 加锁后的申请记录
     */
    HrAttApply selectOwnedByUserForUpdate(@Param("id") Long id, @Param("orgId") Long orgId,
                                          @Param("userId") Long userId);

    /**
     * 锁定组织用户行，串行化同一员工不同草稿的累计、冲突与余额校验窗口。
     *
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 被锁定的用户ID
     */
    Long lockUserForSubmit(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询调用方重复保存产生的申请。
     *
     * @param orgId           组织ID
     * @param userId          组织用户ID
     * @param applyType       申请类型
     * @param clientRequestNo 调用方请求号
     * @return 原申请
     */
    HrAttApply selectByClientRequestNo(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                       @Param("applyType") Integer applyType,
                                       @Param("clientRequestNo") String clientRequestNo);

    /**
     * 分页查询本人考勤申请。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @DataScope(tableAlias = {"a"}, tableColumn = {"user_id"})
    Page<HrAttApplyPageRespVo> selectApplyPage(Page<HrAttApplyPageRespVo> page,
                                               @Param("reqVo") HrAttApplyPageReqVo reqVo);

    /**
     * 校验本人、列表数据权限范围或生效审批节点人员的详情查看资格。
     *
     * @param id    申请ID
     * @param orgId 当前组织ID
     * @param reqVo 当前用户及切面注入的数据范围
     * @return 是否允许查看
     */
    @DataScope(tableAlias = {"a"}, tableColumn = {"user_id"})
    boolean hasDetailPermission(@Param("id") Long id, @Param("orgId") Long orgId,
                                @Param("reqVo") PermissionParamVo reqVo);


    @DataScope(tableAlias = {"a"}, tableColumn = {"user_id"})
    Page<DownListVo> funnelEmployee(Page<DownListVo> page, @Param("reqVo") HrAttApplyPageReqVo reqVo);

    @DataScope(tableAlias = {"a"}, tableColumn = {"user_id"})
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrAttApplyPageReqVo reqVo);


    /**
     * 锁定并判断四类时段申请是否冲突，返回命中的冲突申请（类型/单号/起止时间）用于提示。
     *
     * @param apply 当前申请
     * @return 冲突申请，无冲突返回 null
     */
    HrAttApply hasTimeConflictForUpdate(@Param("apply") HrAttApply apply);

    /**
     * 查找占用申请日期的另一张加班单。
     *
     * @param orgId 组织ID
     * @param userId 申请人用户ID
     * @param excludeId 当前编辑或提交的申请ID
     * @param from 首日零点
     * @param to 末日次日零点
     * @return 首张冲突单
     */
    HrAttApply findOvertimeDayConflict(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                      @Param("excludeId") Long excludeId, @Param("from") Date from,
                                      @Param("to") Date to);

    /**
     * 按业务状态进行条件更新，避免并发回调覆盖。
     *
     * @param id         申请ID
     * @param orgId      组织ID
     * @param fromStatus 原状态
     * @param toStatus   目标状态
     * @param flowStatus 流程状态
     * @param userId     操作人ID
     * @return 更新记录数
     */
    int updateBusinessStatus(@Param("id") Long id, @Param("orgId") Long orgId,
                             @Param("fromStatus") Integer fromStatus, @Param("toStatus") Integer toStatus,
                             @Param("flowStatus") Integer flowStatus, @Param("userId") Long userId);

    /**
     * 批量查询指定人员、指定业务时间范围内指定类型的已通过申请。
     *
     * <p>供节点组装阶段一次性取齐请假、外出、出差、加班四类申请，避免在节点循环中
     * 按类型分别查询。单员工重算传一个 userId，批量重算传整组人员。</p>
     *
     * <p>时间条件按业务区间相交判断：{@code start_time < 结束} 且 {@code end_time > 开始}，
     * 因此跨日申请会在其覆盖的每个业务日各命中一次。</p>
     *
     * @param orgId         组织ID
     * @param userIds       组织用户ID集合，不可为空
     * @param rangeStart    业务区间开始时间（不含）
     * @param rangeEnd      业务区间结束时间（不含）
     * @param applyTypes    申请类型集合
     * @param businessStatus 业务状态，取已通过
     * @return 命中申请列表，无命中返回空列表
     */
    List<HrAttApply> selectApprovedByUsersInRange(@Param("orgId") Long orgId,
                                                  @Param("userIds") Collection<Long> userIds,
                                                  @Param("rangeStart") Date rangeStart,
                                                  @Param("rangeEnd") Date rangeEnd,
                                                  @Param("applyTypes") Collection<Integer> applyTypes,
                                                  @Param("businessStatus") Integer businessStatus);

    /**
     * 查询本人打卡首页业务日的生效申请，只读取逐单展示字段，不计算时长。
     *
     * @param orgId 登录组织ID
     * @param userId 登录组织用户ID
     * @param day 首页业务日期，用于匹配固化请假覆盖
     * @param rangeStart 业务日零点，上海时区
     * @param rangeEnd 次日零点或跨夜班次结束时间，不包含
     * @return 按开始时间及ID排序的四类已通过申请，不含补卡
     */
    List<HrAttPunchApplicationRespVo> selectCurrentApplications(@Param("orgId") Long orgId,
            @Param("userId") Long userId, @Param("day") LocalDate day,
            @Param("rangeStart") Date rangeStart, @Param("rangeEnd") Date rangeEnd);

    /**
     * 查询目标业务日有已通过非补卡申请的员工，供日结果初始化补齐无考勤组人员。
     *
     * @param orgId 组织ID
     * @param day 目标业务日
     * @return 申请人用户ID
     */
    List<Long> selectApprovedApplicantIdsByDay(@Param("orgId") Long orgId, @Param("day") LocalDate day);

}
