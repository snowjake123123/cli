package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingWarnRuleRemind;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 预警规则触达对象关联表数据访问层（规则表 1:N,按 rule_id 删旧插新整批重建）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-11
 */
@Mapper
public interface FmsTaxRefundFilingWarnRuleRemindMapper extends JhBaseMapper<FmsTaxRefundFilingWarnRuleRemind> {

    @Delete("DELETE FROM fms_tax_refund_filing_warn_rule_remind WHERE rule_id = #{ruleId} AND org_id = #{orgId}")
    void deleteForRule(@Param("ruleId") Long ruleId, @Param("orgId") Long orgId);

    /**
     * 指定岗位 → 启用状态用户 ID 列表(sys_user_post 关联,岗位主数据 sys_post 启用)。
     */
    List<Long> selectUserIdsByPost(@Param("postId") Long postId, @Param("orgId") Long orgId);

    /**
     * 指定部门 → 启用状态用户 ID 列表(sys_user.org_id 归属,启用状态)。
     */
    List<Long> selectUserIdsByDept(@Param("deptId") Long deptId, @Param("orgId") Long orgId);

    /**
     * 指定角色 → 启用状态用户 ID 列表(sys_user_role 关联,角色主数据 sys_role 启用)。
     */
    List<Long> selectUserIdsByRole(@Param("roleId") Long roleId, @Param("orgId") Long orgId);

    /** 已关联且没有合同附件的销售、采购订单制单人。 */
    List<Long> selectMissingContractOwnerIds(@Param("filingId") Long filingId, @Param("orgId") Long orgId);

    /**
     * 任务① 备案逾期候选票(有首笔到账 && 进度<8/8):
     * 返回 orgId/tenantId/filingId/customsNo/progressCount/firstReceiptDate/overdueFlag/overdueTime。
     */
    List<Map<String, Object>> selectOverdueCandidates(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT DISTINCT tenant_id AS tenantId, org_id AS orgId FROM fms_tax_refund_filing WHERE delete_flag = 0")
    List<FmsTaxRefundFiling> selectFilingOrganizations();

    /**
     * 任务② 预警提醒候选票(指定组织,有首笔到账 && 进度<8/8 && 到账+偏移天数 ≤ 今天):
     * 返回 orgId/tenantId/customsNo/progressCount;offsets 为规则预警点的天数偏移集合(任一到达即命中)。
     */
    List<Map<String, Object>> selectWarnRemindCandidates(@Param("orgId") Long orgId,
                                                         @Param("offsets") List<Integer> offsets);

    /**
     * 置主表逾期标识(首逾):overdue_flag=1、overdue_time=当天(仅首次,已标识的票不重复调用)。
     */
    int markOverdueFlag(@Param("filingId") Long filingId, @Param("overdueTime") java.util.Date overdueTime);

    /**
     * 消除主表逾期标识(备案完成 8/8):overdue_flag=0,overdue_time 保留追溯。
     */
    int clearOverdueFlag(@Param("filingId") Long filingId);
}
