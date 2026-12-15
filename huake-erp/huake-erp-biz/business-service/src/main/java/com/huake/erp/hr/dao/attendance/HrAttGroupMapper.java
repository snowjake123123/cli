package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttEmployeeMainDeptVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤组主档 Mapper。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Mapper
public interface HrAttGroupMapper extends BaseMapper<HrAttGroup> {

    /**
     * 分页查询考勤组列表。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<HrAttGroupPageRespVo> selectGroupPage(Page<HrAttGroupPageRespVo> page,
                                               @Param("reqVo") HrAttGroupPageReqVo reqVo);

    /**
     * 一次关联查询指定版本、指定范围用途的有效员工，包含尚未生效版本。
     *
     * @param orgId 当前登录组织ID
     * @param groupVersionId 考勤组版本ID
     * @param scopeUsage 范围用途：1需要打卡，2无需打卡
     * @return 员工基本及任职信息
     */
    List<HrAttGroupEmployeeRespVo> listGroupEmployees(@Param("orgId") Long orgId,
                                                     @Param("groupVersionId") Long groupVersionId,
                                                     @Param("scopeUsage") Integer scopeUsage);

    /**
     * 动态漏斗-负责人（仅动态漏斗需要接口；考勤类型/考勤方式为静态漏斗由前端固定选项）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 负责人漏斗选项
     */
    Page<DownListVo> funnelLeader(Page<DownListVo> page, @Param("reqVo") HrAttGroupPageReqVo reqVo);

    /**
     * 按组织+名称统计，用于名称唯一性校验（按业务组维度：身份行+影子行都参与唯一）。
     *
     * @param orgId           组织ID
     * @param groupName       考勤组名称
     * @param excludeSourceId 排除的业务组身份行ID（修改时传身份行id，可为null）
     * @return 命中数量
     */
    int countByName(@Param("orgId") Long orgId,
                    @Param("groupName") String groupName,
                    @Param("excludeSourceId") Long excludeSourceId);

    /**
     * 统计组织内在职员工数（范围模式=全部时的人数）。
     *
     * @param orgId 组织ID
     * @return 在职员工数
     */
    int countAllActiveEmployees(@Param("orgId") Long orgId);

    /**
     * 按部门与人员集合统计去重后的在职员工数（自定义范围时的人数）。
     *
     * @param orgId   组织ID
     * @param deptIds 部门ID集合
     * @param userIds 人员用户ID集合
     * @return 去重在职员工数
     */
    int countScopeEmployees(@Param("orgId") Long orgId,
                            @Param("deptIds") List<Long> deptIds,
                            @Param("userIds") List<Long> userIds);

    /**
     * 查询组织内员工及其主部门（考勤组范围选择的人员数据源）。
     *
     * <p>以员工档案为主体，排除离职档案（hr_employee_file_job 存在离职行即视为离职）；
     * 未关联账号的员工照常返回，关联账号须未删除且非禁用；
     * 主部门取 `hr_employee_file_dept_post.is_main = 1`，多条时取最小 dept_id。</p>
     *
     * @param orgId       组织ID
     * @param excludeSelf 是否排除当前登录用户（默认false）
     * @param userId      当前登录用户ID（用于排除当前登录用户）
     * @return 员工+主部门行列表
     */
    List<HrAttEmployeeMainDeptVo> listEmployeeMainDept(@Param("orgId") Long orgId, @Param("excludeSelf") Boolean excludeSelf, @Param("userId") Long userId);

    /**
     * 读取含未来配置的最新管理视图，主档只保存身份。
     *
     * @param id 稳定组ID
     * @return 最新配置视图
     */
    HrAttGroup selectLatest(@Param("id") Long id);

    /**
     * 批量读取组织内最新管理视图。
     *
     * @param orgId 组织ID
     * @return 最新配置视图
     */
    List<HrAttGroup> selectLatestForOrg(@Param("orgId") Long orgId);

    /**
     * 历史展示读取稳定名称，删除主档不删除历史身份。
     *
     * @param orgId 组织ID
     * @param ids   稳定组ID集合
     * @return 身份摘要
     */
    List<HrAttGroup> selectIdentities(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);
}
