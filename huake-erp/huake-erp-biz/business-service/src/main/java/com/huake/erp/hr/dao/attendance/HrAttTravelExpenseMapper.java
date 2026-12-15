package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpensePageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelExpensePageRespVo;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出差报销关联 Mapper。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Mapper
public interface HrAttTravelExpenseMapper extends BaseMapper<HrAttTravelExpense> {

    /**
     * 批量写入出差报销关联。
     */
    int insertBatch(@Param("items") List<HrAttTravelExpense> items);

    /**
     * 分页查询可关联的差旅报销单。
     *
     * <p>范围为当前组织内有效（未删除、未作废）的差旅报销单（bill_type=45），
     * 排除已被其他审批中、已通过出差申请绑定的报销单；数据权限口径与
     * 差旅报销单列表页一致（fms_expense_apply.create_by）。</p>
     *
     * @param page      分页参数
     * @param condition 查询条件（含数据权限注入点）
     * @return 可关联报销单分页
     */
    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<HrAttTravelExpensePageRespVo> selectLinkableExpensePage(Page<HrAttTravelExpensePageRespVo> page,
                                                                 @Param("condition") HrAttTravelExpensePageReqVo condition);

    /**
     * 按主键查询差旅报销单并对行加排他锁，供绑定互斥校验使用。
     *
     * @param expenseId 报销单ID
     * @param condition 组织及数据权限条件，与候选列表一致
     * @return 报销单行数据；不存在或非差旅报销单时为空
     */
    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    HrAttTravelExpensePageRespVo selectExpenseForUpdate(@Param("expenseId") Long expenseId,
                                                       @Param("condition") HrAttTravelExpensePageReqVo condition);

    /**
     * 当前读并锁定已关联的申请及关联行，串行化草稿提交与报销接管。
     *
     * @param expenseId 报销单ID
     * @param orgId 组织ID
     * @return 已关联申请的ID与业务状态
     */
    List<HrAttApply> selectLinkedAppliesForUpdate(@Param("expenseId") Long expenseId, @Param("orgId") Long orgId);
}
