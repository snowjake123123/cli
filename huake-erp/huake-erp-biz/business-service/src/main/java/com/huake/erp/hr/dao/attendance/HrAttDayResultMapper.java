package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 每日考勤结果 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttDayResultMapper extends BaseMapper<HrAttDayResult> {
    /**
     * 批量查询与申请覆盖实际重叠的已保存原生跨夜业务日，仅使用冻结班次。
     *
     * @param apply 申请身份及起止时间，请假优先使用固化覆盖范围
     * @param days 非空的候选业务日集合
     * @return 受影响业务日期，去重升序
     */
    List<LocalDate> selectApplicationOvernightDays(@Param("apply") HrAttApply apply,
                                                  @Param("days") Collection<LocalDate> days);
    /**
     * 一次CAS覆盖钉钉日结果及可空统计，成功后数据库版本递增，不改变原生局部更新策略。
     *
     * @param row 待保存的外部日结果，version为读取时版本
     * @return 更新行数
     */
    int updateImportedResult(@Param("row") HrAttDayResult row);

    /**
     * 按主键游标筛选到期待结算的原生人员日，以及近31个自然日待初始化出勤资格的可靠记录。
     *
     * <p>由忽略租户的结算任务调用，不依赖当前考勤组或人员范围；到期节点的历史日期不设下界，
     * 空出勤标记回溯近31个自然日（含今天）。</p>
     *
     * @param lastId 上一批最后一条日结果ID，首次为0
     * @param today 本轮任务开始时的业务日期
     * @param now 本轮任务开始时间，仅选择严格早于此时关闭的节点窗口
     * @param shardIndex 用户ID取模的当前分片
     * @param shardTotal 总分片数，至少为1
     * @param limit 单批数据库查询条数
     * @return 仅含日结果ID、租户、组织、用户和业务日期的候选记录
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttDayResult> selectPendingSettlement(@Param("lastId") long lastId, @Param("today") LocalDate today,
                                                @Param("now") Date now, @Param("shardIndex") int shardIndex,
                                                @Param("shardTotal") int shardTotal, @Param("limit") int limit);

    /**
     * 按日窗口一次筛选昨日和次日的开放候选业务日，详细资格仍由节点判断。
     *
     * @param orgId 可信组织
     * @param userId 登录用户
     * @param today 当天业务日期
     * @param now 当前时间
     * @return 最多两个相邻业务日期
     */
    List<LocalDate> selectOpenAdjacentDays(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                     @Param("today") LocalDate today, @Param("now") Date now);

    /**
     * 读取员工日权威目标及结果；写路径取得行锁后保持到提交。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @param day    纯业务日期
     * @param locked 是否为写入锁定读取
     * @return 持续日记录
     */
    HrAttDayResult selectDay(@Param("orgId") Long orgId, @Param("userId") Long userId,
                             @Param("day") LocalDate day, @Param("locked") boolean locked);

    /**
     * 批量读取本业务日记录，配置登记和批量计算共用。
     *
     * @param orgId   组织ID
     * @param day     业务日期
     * @param userIds 非空人员集合
     * @return 日记录
     */
    List<HrAttDayResult> selectDays(@Param("orgId") Long orgId, @Param("day") LocalDate day,
                                    @Param("userIds") Collection<Long> userIds);

    /**
     * 在当前Mapper会话批量初始化人员日，清除此前缓存的空记录并保留结果列默认值。
     *
     * @param rows 非空初始化集合，主键沿用MyBatis-Plus的ASSIGN_ID自动填充
     * @return 实际新增行数
     */
    int insertInitialRows(@Param("list") List<HrAttDayResult> rows);

    /**
     * 批量登记目标配置，原结果与已计算引用不变，递增日记录CAS。
     *
     * @param orgId 组织ID
     * @param day   业务日期
     * @param rows  已存在的原生日记录，仅使用用户ID与目标引用
     * @return 更新行数
     */
    int updateTargets(@Param("orgId") Long orgId, @Param("day") LocalDate day,
                      @Param("rows") List<HrAttDayResult> rows);

    /**
     * 查询指定组在目标日实际绑定的人员，不读取最新管理范围。
     *
     * @param orgId    组织ID
     * @param day      业务日期
     * @param groupIds 稳定组ID集合
     * @return 人员日记录
     */
    List<HrAttDayResult> selectTargetMembers(@Param("orgId") Long orgId, @Param("day") LocalDate day,
                                             @Param("groupIds") Collection<Long> groupIds);

    /**
     * 取本日前每个员工最后一次权威归属，供每日初始化继承。
     *
     * @param orgId 组织ID
     * @param day   待初始化日期
     * @return 员工最近的日记录
     */
    List<HrAttDayResult> selectPreviousTargets(@Param("orgId") Long orgId, @Param("day") LocalDate day);

    /**
     * 查询当前组织员工档案权限内按业务条件筛选的考勤记录。
     *
     * @param page  数据库分页参数
     * @param reqVo 包含可信组织ID的业务筛选
     * @return 记录分页
     */
    Page<HrAttRecordPageRespVo> selectRecordPage(Page<HrAttRecordPageRespVo> page,
                                                 @Param("reqVo") HrAttRecordPageReqVo reqVo);

    /**
     * 一次读取已授权当前页所绑定的版本元数据，不查询最新主档或逐行加载配置。
     *
     * @param orgId     可信组织ID
     * @param resultIds 服务端当前页原生日结果ID
     * @return 按版本ID去重的身份元数据
     */
    List<HrAttGroupVersion> selectPageVersionIdentities(@Param("orgId") Long orgId,
                                                        @Param("resultIds") List<Long> resultIds);

    /**
     * 一次聚合当前页的四类生效申请条数，按业务日边界及申请ID去重。
     *
     * @param orgId 可信组织ID
     * @param rows  已授权当前页记录及申请时间边界
     * @return 仅含日结果ID与四类申请条数的记录
     */
    List<HrAttRecordPageRespVo> selectPageApplyCounts(@Param("orgId") Long orgId,
                                                      @Param("rows") List<HrAttRecordPageRespVo> rows);

    /**
     * 一次读取已授权当前页的有效基础节点分钟，结果仅供展示，不触发重算。
     *
     * @param orgId     可信组织ID
     * @param resultIds 当前页原生日结果ID
     * @return 可关联固定槽的有效班次节点
     */
    List<HrAttDayNode> selectPageResultNodes(@Param("orgId") Long orgId, @Param("resultIds") List<Long> resultIds);

    /**
     * 查询当前组织员工档案权限内全部日结果的最大固定段号，不受业务筛选影响。
     *
     * @param reqVo 可信组织及服务端员工权限，只消费组织和权限字段
     * @return 最大固定段号0至3，无固定槽返回0
     */
    Integer selectOrgMaxSegmentNo(@Param("reqVo") HrAttRecordPageReqVo reqVo);

    /**
     * 分页查询姓名候选，保留普通查询上下文并排除全部漏斗筛选。
     *
     * @param page  数据库分页参数
     * @param reqVo 已注入权限并清除漏斗条件的查询
     * @return 员工ID与名称候选
     */
    Page<DownListVo> funnelEmployee(Page<DownListVo> page, @Param("reqVo") HrAttRecordPageReqVo reqVo);

    /**
     * 分页查询部门候选，保留普通查询上下文并排除全部漏斗筛选。
     *
     * @param page  数据库分页参数
     * @param reqVo 已注入权限并清除漏斗条件的查询
     * @return 部门ID与名称候选
     */
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrAttRecordPageReqVo reqVo);

    /**
     * 按组织边界查询考勤记录详情，不限制人员数据范围。
     *
     * @param id    日结果ID
     * @param orgId 当前组织ID
     * @return 日结果，不属于当前组织或不存在时为空
     */
    HrAttRecordPageRespVo selectRecordDetail(@Param("id") Long id,
                                             @Param("orgId") Long orgId);

    /**
     * 按当前员工档案数据权限读取补算目标。
     *
     * @param id 日结果ID
     * @param reqVo 服务端注入的组织及员工权限
     * @return 可操作日结果，不可见时为空
     */
    HrAttRecordPageRespVo selectRecalculationRecord(@Param("id") Long id,
                                                   @Param("reqVo") HrAttRecordPageReqVo reqVo);

    /**
     * 申请区间批量读取已冻结人员日依据。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @param days   业务日期集合
     * @return 人员日记录
     */
    List<HrAttDayResult> selectUserDates(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                         @Param("days") Collection<LocalDate> days);
}
