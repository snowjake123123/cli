package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttTravelExpenseMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpenseBindReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpensePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpenseUnbindReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelExpensePageRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 出差申请与差旅报销单的增量绑定、解绑服务。
 *
 * <p>草稿保存和详情追加共用权威校验；仅审批中、已通过的出差占用报销单。
 * 草稿等无效占用可被接管，绑定请求不会删除当前申请的原有关联。</p>
 *
 * @author xiaokang
 * @since 2026-10-08
 */
@Service
@Slf4j
public class HrAttTravelExpenseLinkService {

    @Resource
    private HrAttApplyService applyService;

    @Resource
    private HrAttTravelExpenseMapper hrAttTravelExpenseMapper;

    /**
     * 分页查询本人或权限范围内可关联的差旅报销单。
     *
     * @param reqVo 查询条件（含 excludeApplyId 与数据权限注入点）
     * @return 可关联报销单分页
     */
    public Page<HrAttTravelExpensePageRespVo> page(HrAttTravelExpensePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        Page<HrAttTravelExpensePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return hrAttTravelExpenseMapper.selectLinkableExpensePage(page, reqVo);
    }

    /**
     * 出差申请增量追加差旅报销单，空集合不变更，重复关联幂等。
     *
     * @param reqVo 出差申请ID与报销单ID集合
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> bind(HrAttTravelExpenseBindReqVo reqVo) {
        HrAttApply apply = requireLinkableApply(reqVo.getApplyId());
        appendExpenses(apply, reqVo.getExpenseIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 在调用方已锁定申请的事务中追加关联，草稿保存和提交校验也使用此入口。
     *
     * @param apply 已锁定且通过归属、生命周期校验的出差申请
     * @param expenseIds 本次关联的报销单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void appendExpenses(HrAttApply apply, List<Long> expenseIds) {
        List<HrAttTravelExpense> additions = new ArrayList<>();
        // 按报销单ID顺序加锁，批量写入前完成全部权限和占用校验。
        for (Long expenseId : normalizeExpenseIds(expenseIds).stream().sorted().toList()) {
            HrAttTravelExpense entity = prepareBinding(apply, expenseId);
            if (entity != null) {
                additions.add(entity);
            }
        }
        if (!additions.isEmpty()) {
            hrAttTravelExpenseMapper.insertBatch(additions);
        }
    }

    /**
     * 出差申请解绑差旅报销单（单条，物理删除关联行）。
     *
     * @param reqVo 出差申请ID与报销单ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> unbind(HrAttTravelExpenseUnbindReqVo reqVo) {
        HrAttApply apply = requireLinkableApply(reqVo.getApplyId());
        requireExpenseForUpdate(apply, reqVo.getExpenseId());
        int rows = hrAttTravelExpenseMapper.delete(Wrappers.<HrAttTravelExpense>lambdaQuery()
                .eq(HrAttTravelExpense::getApplyId, apply.getId())
                .eq(HrAttTravelExpense::getOrgId, apply.getOrgId())
                .eq(HrAttTravelExpense::getExpenseId, reqVo.getExpenseId()));
        if (rows == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_EXPENSE_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 按报销单ID删除其全部关联行，供财务侧删除差旅报销单时同步调用。
     *
     * <p>报销单已删除，关联必须解除，故不校验申请生命周期窗口与操作人归属；
     * 加入调用方事务（默认 REQUIRED 传播），删除与解绑同生共死。</p>
     *
     * @param expenseId 报销单ID（fms_expense_apply.apply_id）
     * @return 删除的关联行数
     */
    public int unbindByExpenseId(Long expenseId) {
        return unbindByExpenseIds(List.of(expenseId));
    }

    /**
     * 财务侧删除或整单作废时批量清理当前组织的关联，与财务动作共用事务。
     *
     * @param expenseIds 已删除或已作废的报销单ID
     * @return 删除行数
     */
    public int unbindByExpenseIds(Collection<Long> expenseIds) {
        if (CollUtil.isEmpty(expenseIds)) {
            return 0;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return hrAttTravelExpenseMapper.delete(Wrappers.<HrAttTravelExpense>lambdaQuery()
                .eq(HrAttTravelExpense::getOrgId, simpleUser.getOrgId())
                .in(HrAttTravelExpense::getExpenseId, expenseIds));
    }

    /**
     * 锁定并权威校验报销单，不采信客户端及历史关联中的状态快照。
     */
    private HrAttTravelExpensePageRespVo requireExpenseForUpdate(HrAttApply apply, Long expenseId) {
        HrAttTravelExpensePageReqVo condition = new HrAttTravelExpensePageReqVo();
        condition.setOrgId(apply.getOrgId());
        HrAttTravelExpensePageRespVo expense = hrAttTravelExpenseMapper.selectExpenseForUpdate(expenseId, condition);
        if (expense == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_EXPENSE_NOT_LINKABLE);
        }
        if (!Objects.equals(expense.getSettledFlag(), 0)) {
            throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_EXPENSE_INVALID);
        }
        return expense;
    }

    /**
     * 准备单张报销关联，当前读并锁定旧申请，避免草稿接管与提交同时成功。
     */
    private HrAttTravelExpense prepareBinding(HrAttApply apply, Long expenseId) {
        HrAttTravelExpensePageRespVo expense = requireExpenseForUpdate(apply, expenseId);
        List<HrAttApply> linkedApplies = hrAttTravelExpenseMapper.selectLinkedAppliesForUpdate(
                expenseId, apply.getOrgId());
        boolean occupied = linkedApplies.stream()
                .filter(linked -> !Objects.equals(linked.getId(), apply.getId()))
                .anyMatch(linked -> Objects.equals(linked.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())
                        || Objects.equals(linked.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode()));
        if (occupied) {
            throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_EXPENSE_BOUND);
        }
        // 报销单行锁与旧申请行锁内接管无效关联，不删除当前申请的其他报销单。
        int removed = hrAttTravelExpenseMapper.delete(Wrappers.<HrAttTravelExpense>lambdaQuery()
                .eq(HrAttTravelExpense::getOrgId, apply.getOrgId())
                .eq(HrAttTravelExpense::getExpenseId, expenseId)
                .ne(HrAttTravelExpense::getApplyId, apply.getId()));
        if (removed > 0) {
            log.info("接管无效出差报销关联，expenseId={}，applyId={}，removed={}，previousApplyIds={}",
                    expenseId, apply.getId(), removed, linkedApplies.stream().map(HrAttApply::getId).toList());
        }
        if (linkedApplies.stream().anyMatch(linked -> Objects.equals(linked.getId(), apply.getId()))) {
            return null;
        }
        HrAttTravelExpense entity = new HrAttTravelExpense();
        entity.setId(IdWorker.getId());
        entity.setApplyId(apply.getId());
        entity.setExpenseId(expense.getExpenseId());
        entity.setExpenseCode(expense.getExpenseCode());
        entity.setExpenseType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getDesc());
        entity.setExpenseStatus(expense.getExpenseStatus());
        entity.setSettledFlag(expense.getSettledFlag());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        entity.setCreateBy(simpleUser.getUserId());
        entity.setCreateTime(new Date());
        entity.setOrgId(apply.getOrgId());
        entity.setTenantId(apply.getTenantId());
        return entity;
    }

    /**
     * 加载本人原生出差申请，仅已通过且没有在途或通过的取消审批时允许维护关联。
     */
    private HrAttApply requireLinkableApply(Long applyId) {
        HrAttApply apply = applyService.requireOwnedForUpdate(applyId);
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TYPE_INVALID);
        }
        if (!Objects.equals(apply.getSource(), HrAttSourceEnum.NATIVE.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_SOURCE_READONLY);
        }
        Integer status = apply.getBusinessStatus();
        // 取消审批已通过的出差在退账完成前仍是「已通过」，但随后会解绑报销，不允许再挂接。
        if (!Objects.equals(status, HrAttBusinessStatusEnum.APPROVED.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        return apply;
    }

    /**
     * 目标报销单集合规范化：去 null、去重并保持传入顺序。
     */
    private Set<Long> normalizeExpenseIds(List<Long> expenseIds) {
        if (CollUtil.isEmpty(expenseIds)) {
            return new LinkedHashSet<>();
        }
        return expenseIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
