package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.exceptions.UtilException;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.model.base.constants.AdminConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.node.BaseNode;
import com.huake.erp.model.base.model.node.ForestNodeMerger;
import com.huake.erp.model.base.model.node.TreeNode;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.app.SysAppDeptRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.event.SaleQuotaUserChangeEvent;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeItem;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysPostDeptMapper;
import com.huake.erp.user.dao.SysRoleDeptMapper;
import com.huake.erp.user.dao.SysUserDeptMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysPostDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.enums.SysDeptQuoteEnum;
import com.huake.erp.user.vo.req.CommonDataVo;
import com.huake.erp.user.vo.req.CommonTreeSortVo;
import com.huake.erp.user.vo.req.SysDeptReqVo;
import com.huake.erp.user.vo.req.SysDeptUpsertVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysDeptFindUserVo;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysDeptUserRespVo;
import com.huake.erp.user.vo.resp.SysDeptVo;
import com.huake.erp.user.vo.resp.SysPostDeptDataVo;
import com.huake.erp.user.vo.resp.SysUserDeptDataVo;
import com.huake.erp.user.vo.resp.SysUserDeptPostRespVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 针对表【sys_dept(部门的表)】的数据库操作Service实现
 *
 * @author xiaokang
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysDeptService extends ServiceImpl<SysDeptMapper, SysDept> {

    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BusinessService businessService;
    @Resource
    private IService<SysCodeRuleBill> codeRuleBillService = SpringUtil.getBean("codeRuleBillService");
    @Resource
    private SysUserDeptMapper sysUserDeptMapper;
    @Resource
    private SysPostDeptMapper postDeptMapper;
    @Resource
    private SysRoleDeptMapper roleDeptMapper;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    public static <T> Predicate<T> distinctByDeptId(Function<? super T, ?> keyExtractor) {
        Set<Object> seen = ConcurrentHashMap.newKeySet();
        return t -> seen.add(keyExtractor.apply(t));
    }

    /**
     * 新增部门
     *
     * @param deptAddVo 部门信息
     * @return 保存结果
     */
    @CacheEvict(cacheNames = {"dept"}, allEntries = true)
    public BaseResult<Integer> saveDept(SysDeptUpsertVo deptAddVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验是否存在同名部门
        boolean nameUnique = checkDeptNameUnique(deptAddVo, null);
        if (!nameUnique) {
            return BaseResult.ofFailWithArgs(AdminErrorCode.DEPT_NAME_EXIST, deptAddVo.getDeptName());
        }
        SysDept sysDept = new SysDept();
        BeanUtil.copyProperties(deptAddVo, sysDept);
        // 获取父节点对应的最大排序方式
        Integer maxSort = baseMapper.getMaxSort(sysDept.getParentId(), sysDept.getOrgId());
        maxSort = ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE;

        sysDept.setDeptId(IdWorker.getId());
        sysDept.setDeptOrder(maxSort);

        // 校验并设置部门编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ORGANIZATIONAL_STRUCTURE, BizSourceBillTypeEnum.ORG_DEPT, sysDept.getDeptId(),
                sysDept.getDeptCode(), sysDept.getOrgId(), user.getTenantId());
        try {
            sysDept.setDeptCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
        } catch (UtilException e) {
            if (e.getCause().getCause() != null) {
                Throwable cause = e.getCause().getCause();
                if (cause instanceof ServiceException se) {
                    throw se;
                }
            }
            throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
        }
        if (Boolean.TRUE.equals(SecurityUtil.getUser().getIsTenantAdmin())) {
            sysDept.setCreateBy(CommonConstants.TENANT_CREATE_BY);
        }
        baseMapper.insert(sysDept);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改部门
     *
     * @param deptVo 部门信息
     * @return int
     */
    @CacheEvict(cacheNames = {"dept"}, allEntries = true)
    public BaseResult<Integer> updateDept(SysDeptUpsertVo deptVo) {
        boolean nameUnique = checkDeptNameUnique(deptVo, deptVo.getDeptId());
        if (!nameUnique) {
            return BaseResult.ofFailWithArgs(AdminErrorCode.DEPT_NAME_EXIST, deptVo.getDeptName());
        }
        SysDept sysDept = super.getById(deptVo.getDeptId());
        if (Objects.isNull(sysDept)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_NOT_EXIST);
        }
        if (deptVo.getDeptId().equals(deptVo.getParentId())) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_ID_INVALID);
        }
        List<SysDept> sysDeptList = baseMapper.selectChildDept(Collections.singletonList(deptVo.getDeptId()));
        if (sysDeptList.stream().anyMatch(dept -> Objects.equals(dept.getDeptId(), deptVo.getParentId()))) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_CANNOT_MAKE_CHILD_PARENT);
        }

        LambdaUpdateWrapper<SysDept> updateWrapper = new LambdaUpdateWrapper<SysDept>()
                .set(SysDept::getDeptName, deptVo.getDeptName())
                .set(SysDept::getDeptEnName, deptVo.getDeptEnName())
                .set(SysDept::getDeptStatus, deptVo.getDeptStatus())
                .set(SysDept::getParentId, deptVo.getParentId())
                .set(SysDept::getDeptLeader, deptVo.getDeptLeader())
                .eq(SysDept::getDeptId, deptVo.getDeptId());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验部门名称是否存在
     *
     * @param deptAddVo 部门名称
     * @param deptId    部门id
     * @return true or false
     */
    private boolean checkDeptNameUnique(SysDeptUpsertVo deptAddVo, Long deptId) {
        // 校验同组织下 是否存在同名部门
        String deptName = deptAddVo.getDeptName();
        LambdaQueryWrapper<SysDept> qw = new LambdaQueryWrapper<>();
        qw.eq(SysDept::getDeptName, deptName);
        qw.eq(SysDept::getParentId, deptAddVo.getParentId());
        qw.eq(SysDept::getOrgId, deptAddVo.getOrgId());
        qw.eq(SysDept::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(deptId)) {
            qw.ne(SysDept::getDeptId, deptId);
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            log.error("部门名称已存在-部门名称:{}", deptName);
            return false;
        }
        return true;
    }

    /**
     * 部门分页列表
     *
     * @param deptReqVo 查询条件
     * @return #{@link SysDeptVo}
     */
    @Cacheable(cacheNames = "dept:pageDept",
            unless = "#result.data == null "
                    + "|| #result.data.records == null "
                    + "|| #result.data.records?.size() == 0")
    public BaseResult<Page<SysDeptVo>> pageDept(SysDeptReqVo deptReqVo) {
        Integer pageNum = deptReqVo.getPageNum();
        Integer pageSize = deptReqVo.getPageSize();
        Page<SysDeptVo> page = new Page<>(pageNum, pageSize);
        List<Long> deptLeaders = deptReqVo.getDeptLeaders();
        if (CollUtil.isNotEmpty(deptLeaders) && deptLeaders.contains(NumberConstants.LONG_ZERO)) {
            deptLeaders.remove(NumberConstants.LONG_ZERO);
            deptReqVo.setDeptLeadersContainsEmpty(true);
        }
        List<Long> parentDeptIds = deptReqVo.getParentDeptIds();
        if (CollUtil.isNotEmpty(parentDeptIds) && parentDeptIds.contains(NumberConstants.LONG_ZERO)) {
            parentDeptIds.remove(NumberConstants.LONG_ZERO);
            deptReqVo.setParentDeptIdsContainsEmpty(true);
        }

        return BaseResult.ofSuccess(baseMapper.selectDeptList(page, deptReqVo));
    }

    /**
     * 逻辑删除部门
     *
     * @param idList 部门ids
     * @return int
     */
    @CacheEvict(cacheNames = {"dept"}, allEntries = true)
    public BaseResult<Object> deleteDept(List<Long> idList) {
        if (CollectionUtils.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        if (idList.contains(AdminConstants.ROOT_DEPT_ID)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_DELETE_ROOT);
        }
        List<SysUser> sysUsers = sysUserQueryService.selectUserByDeptIds(idList);
        if (!CollectionUtils.isEmpty(sysUsers)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_CONTAIN_USER);
        }
        // 判断是否存在子部门
        List<SysDept> sysDepts = baseMapper.selectChildDept(idList);
        // 判断子节点中是否存在启用的子部门
        long count = sysDepts.stream().filter(dept -> !idList.contains(dept.getDeptId())).count();
        if (!Objects.equals(NumberConstants.LONG_ZERO, count)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_EXISTS_CHILD);
        }
        // 判断是否被其他业务单据引用
        BaseResult<Object> result = referencedDept(idList);
        if (Objects.nonNull(result)) {
            return result;
        }
        return BaseResult.ofSuccess(baseMapper.updateDeptStatus(idList));
    }

    /**
     * 发现被引用的部门信息
     *
     * @param deptIds 部门id集合
     * @return 是否被引用
     */
    private BaseResult<Object> referencedDept(List<Long> deptIds) {
        // 业务中心
        BaseResult<Object> result = quoteBusiness(deptIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 财务管理
        result = financialManagement(deptIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 人力资源
        return humanResources(deptIds);
    }

    /**
     * 人力资源是否被引用
     *
     * @param deptIds 部门集合
     * @return 部门是否被人力资源引用
     */
    private BaseResult<Object> humanResources(List<Long> deptIds) {
        Integer count = businessService.countQuote(SysDeptQuoteEnum.HR_EMPLOYEE_FILE_BASE_INFO, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_HUMAN_RESOURCES);
        }
        return null;
    }

    /**
     * 财务管理是否被引用
     *
     * @param deptIds 部门集合
     * @return 部门是否被财务引用
     */
    private BaseResult<Object> financialManagement(List<Long> deptIds) {
        // 费用报销单 + 差旅报销单
        Integer count = businessService.countQuoteReimbursement(deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_REIMBURSEMENT);
        }

        // 借款单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_BORROW_MONEY_BILL_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_LOAN_BILL);
        }

        // 还款单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_REPAYMENT_BILL_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_REPAYMENT_ORDER);
        }

        // 付款申请单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_PAYMENT_APPLY_BILL_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_PAYMENT_APPLICATION_FORM);
        }

        // 退款申请单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_REFUND_APPLY_BILL_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_REFUND_REQUEST_FORM);
        }

        // 开票申请单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_INVOICING_APPLICATION, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_INVOICING_APPLICATION);
        }

        // 付款单
        count = businessService.countPaymentOrder(deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_PAYMENT_ORDER);
        }

        // 其他收付款单
        count = businessService.countQuote(SysDeptQuoteEnum.FMS_OTHER_PAYMENT_DOCUMENTS, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_OTHER_PAYMENT_DOCUMENT);
        }

        return null;
    }

    /**
     * 业务中心查询是否被引用
     *
     * @param deptIds 部门id集合
     * @return 部门是否业务中心引用
     */
    private BaseResult<Object> quoteBusiness(List<Long> deptIds) {

        Integer count = businessService.countQuote(SysDeptQuoteEnum.BIZ_SALE_QUOTATION_SHEET, deptIds);
        // 销售报价单
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_SALES_QUOTATION);
        }
        // 出口订单
        count = businessService.countQuote(SysDeptQuoteEnum.BIZ_EXPORT_ORDER_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_EXPORT_ORDER);
        }
        // 内销订单
        count = businessService.countQuote(SysDeptQuoteEnum.BIZ_DOMESTIC_ORDER_BASE, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_DOMESTIC_SALES_ORDERS);
        }
        // 生产任务单
//        count = businessService.countQuoteProductionTaskListByDept(deptIds);
//        if (count.compareTo(NumberConstants.ZERO_INTEGER) > 0) {
//            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_PRODUCTION_TASK_LIST);
//        }
        // 生产退货单
        count = businessService.countQuote(SysDeptQuoteEnum.BIZ_SUPPLY_RETURN, deptIds);
        if (count.compareTo(NumberConstants.INTEGER_ZERO) > 0) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_QUOTE_PRODUCTION_RETURN_ORDER);
        }
        return null;
    }

    /**
     * 部门树
     *
     * @param orgId 组织ID，可选；传 null 返回全部组织的部门树
     * @return 部门树
     */
    @Cacheable(cacheNames = "dept:deptTree", key = "#orgId", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<OrgTreeNode>> deptTree(Long orgId) {
        return BaseResult.ofSuccess(ForestNodeMerger.merge(baseMapper.deptTree(orgId)));
    }

    /**
     * 部门树人数
     *
     * @return 部门树人数
     */
    @Cacheable(cacheNames = "dept:deptTreeCount", sync = true)
    public BaseResult<Object> deptTreeCount() {
        List<? extends BaseNode> baseNodes = ForestNodeMerger.merge(baseMapper.selectDeptUserCount());
        List<? extends BaseNode> nodes = ForestNodeMerger.mergeC(baseNodes);
        nodes.forEach(v -> ForestNodeMerger.mergeC(v.getChildren()));
        return BaseResult.ofSuccess(nodes);
    }

    /**
     * 部门列表
     *
     * @param deptReqVo 查询条件
     * @return SysDeptVo
     */
    @Cacheable(cacheNames = "dept:getDeptList", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysDeptVo>> getDeptList(SysDeptReqVo deptReqVo) {
        return BaseResult.ofSuccess(baseMapper.selectDeptList(deptReqVo));
    }

    /**
     * 查询部门详情
     *
     * @param deptId 部门id
     * @return {@link SysDeptVo}
     */
    public BaseResult<SysDeptVo> getDeptById(Long deptId) {
        SysDeptVo deptVo = baseMapper.getDeptById(deptId);
        if (Objects.isNull(deptVo)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_NOT_EXIST);
        }
        return BaseResult.ofSuccess(deptVo);
    }

    /**
     * 部门禁用校验是否有关联的启用的用户、角色、岗位、下级部门
     *
     * @param reqVo 启用禁用参数
     * @return BaseResult
     */
    public BaseResult<Integer> checkDisable(EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> idList = reqVo.getIdList();
        List<SysDept> depts = listByIds(idList);
        if (CollUtil.isEmpty(depts)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        List<SysDept> childDepts = baseMapper.selectChildDept(reqVo.getIdList());
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), reqVo.getStatus())) {
            // 禁用时校验子节点信息
            disableDeptCheck(reqVo, childDepts);
        } else if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), reqVo.getStatus())) {
            //部门启用：校验上级部门、部门负责人是否正常，若不正常，则提示：请完善部门信息！
            enableDeptCheck(depts);
        }
        return BaseResult.ofSuccess();
    }

    private void enableDeptCheck(List<SysDept> depts) {
        //部门启用：上级部门不能禁用或删除
        Set<Long> parentIds = depts.stream().map(SysDept::getParentId).filter(d -> Objects.nonNull(d)
                && !Objects.equals(d, NumberConstants.LONG_ZERO)).collect(Collectors.toSet());
        if (CollUtil.isEmpty(parentIds)) {
            return;
        }
        List<SysDept> parentDepts = listByIds(parentIds);
        if (parentIds.size() != parentDepts.size() || parentDepts.stream().anyMatch(dept ->
                Objects.equals(dept.getDeptStatus(), EnableDisableEnum.DISABLE.getValue())
                        || Objects.equals(dept.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
            throw new ServiceException(AdminErrorCode.DEPT_NOT_COMPLETE);
        }
        //部门启用：部门负责人不能禁用或删除
        Set<Long> leaderIds = depts.stream().map(SysDept::getDeptLeader).filter(Objects::nonNull).collect(Collectors.toSet());
        List<SysUser> leaders = sysUserQueryService.getUserByIds(parentIds);
        if (leaderIds.size() != leaders.size() || leaders.stream().anyMatch(user ->
                Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())
                        || Objects.equals(user.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
            throw new ServiceException(AdminErrorCode.DEPT_NOT_COMPLETE);
        }
    }

    private void disableDeptCheck(EnableOrDisableReqVo reqVo, List<SysDept> childDepts) {
        // 判断子节点中是否存在启用的子部门
        if (childDepts.stream().filter(dept -> !reqVo.getIdList().contains(dept.getDeptId()))
                .anyMatch(dept -> Objects.equals(dept.getDeptStatus(), EnableDisableEnum.ENABLE.getValue()))) {
            throw new ServiceException(AdminErrorCode.DEPT_CONTAIN_ENABLE_STATUS);
        }
        // 获取部门下岗位信息
        List<SysPost> postList = postDeptMapper.getPostByDeptIds(reqVo.getIdList());
        // 判断是否存在启用的岗位
        if (postList.stream().anyMatch(i -> Objects.equals(i.getPostStatus(), EnableDisableEnum.ENABLE.getValue()))) {
            throw new ServiceException(AdminErrorCode.POST_CONTAIN_ENABLE_STATUS);
        }
        // 获取部门下所有员工信息
        List<SysUser> userList = sysUserDeptMapper.getUsersByDeptIds(reqVo.getIdList());
        // 判断是否存在启用的用户
        if (userList.stream().anyMatch(i -> Objects.equals(i.getUserStatus(), EnableDisableEnum.ENABLE.getValue()))) {
            throw new ServiceException(AdminErrorCode.USER_CONTAIN_ENABLE_STATUS);
        }
        // 获取部门下的角色信息
        List<SysRole> roleList = roleDeptMapper.getRoleByDeptIds(reqVo.getIdList());
        // 判断是否存在启用的角色
        if (roleList.stream().anyMatch(i -> Objects.equals(i.getRoleStatus(), EnableDisableEnum.ENABLE.getValue()))) {
            throw new ServiceException(AdminErrorCode.ROLE_CONTAIN_ENABLE_STATUS);
        }
    }

    /**
     * 部门启用|停用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    @CacheEvict(cacheNames = {"dept", "user", "role", "post"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = checkDisable(reqVo);
        if (!result.isSuccess()) {
            return result;
        }
        //部门禁用：其关联的岗位、角色、用户，下级部门均切断关联关系
        if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), reqVo.getStatus())) {
            releaseRelation(reqVo.getIdList());
        }
        return QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper, "dept_status");
    }

    private void releaseRelation(List<Long> idList) {
        //已禁用的子节点父节点置空
        List<SysDept> childDeptIds = list(new LambdaQueryWrapper<SysDept>()
                .in(SysDept::getParentId, idList));
        if (CollUtil.isNotEmpty(childDeptIds)) {
            List<Long> childDeptIdList = childDeptIds.stream().map(SysDept::getDeptId).toList();
            update(new LambdaUpdateWrapper<SysDept>()
                    .set(SysDept::getParentId, NumberConstants.LONG_ZERO)
                    .in(SysDept::getDeptId, childDeptIdList)
                    .eq(SysDept::getDeptStatus, EnableDisableEnum.DISABLE.getValue()));
        }
        //删除已禁用岗位关联
        List<SysPost> postByDeptIds = postDeptMapper.getPostByDeptIds(idList);
        if (CollUtil.isNotEmpty(postByDeptIds)) {
            List<Long> postIdList = postByDeptIds.stream().filter(post ->
                    Objects.equals(post.getPostStatus(), EnableDisableEnum.DISABLE.getValue())).map(SysPost::getPostId).toList();
            if (CollUtil.isNotEmpty(postIdList)) {
                postDeptMapper.delete(new LambdaQueryWrapper<SysPostDept>()
                        .in(SysPostDept::getPostId, postIdList)
                        .in(SysPostDept::getDeptId, idList));
            }
        }
        //删除已禁用角色关联
        List<SysRole> roleByDeptIds = roleDeptMapper.getRoleByDeptIds(idList);
        if (CollUtil.isNotEmpty(roleByDeptIds)) {
            List<Long> roleIdList = roleByDeptIds.stream().filter(role ->
                    Objects.equals(role.getRoleStatus(), EnableDisableEnum.DISABLE.getValue())).map(SysRole::getRoleId).toList();
            if (CollUtil.isNotEmpty(roleIdList)) {
                roleDeptMapper.delete(new LambdaQueryWrapper<SysRoleDept>()
                        .in(SysRoleDept::getRoleId, roleIdList)
                        .in(SysRoleDept::getDeptId, idList));
            }
        }
        //删除已禁用用户关联
        List<SysUser> userByDeptIds = sysUserDeptMapper.getUsersByDeptIds(idList);
        if (CollUtil.isNotEmpty(userByDeptIds)) {
            List<Long> userIdList = userByDeptIds.stream().filter(user ->
                    Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())).map(SysUser::getUserId).toList();
            if (CollUtil.isNotEmpty(userIdList)) {
                sysUserDeptMapper.delete(new LambdaQueryWrapper<SysUserDept>()
                        .in(SysUserDept::getUserId, userIdList)
                        .in(SysUserDept::getDeptId, idList));
            }
        }
    }

    /**
     * 根据用户获取所管辖的团队信息 包含子团队的信息
     *
     * @param userId 用户id
     * @return 团队id的集合
     */
    public List<Long> getDeptIdsWithSubByUserId(Long tenantId, Long orgId, Long userId) {
        // 获取子部门
        List<SysDept> childDept = baseMapper.selectChildDeptByUserId(userId, tenantId, orgId);
        if (CollUtil.isNotEmpty(childDept)) {
            return childDept.stream().map(SysDept::getDeptId).toList();
        }
        return Lists.newArrayList();
    }


    /**
     * 查询部门下级子孙部门id集合
     *
     * @param deptIds 部门ids
     * @return Long
     */
    public Set<Long> getDeptIdsWithSubByDeptIds(List<Long> deptIds) {
        List<SysDept> sysDeptList = baseMapper.selectChildDept(deptIds);
        return sysDeptList.stream().map(SysDept::getDeptId).collect(Collectors.toSet());
    }


    /**
     * 根据用户获取自己所属团队 包含子团队的信息
     *
     * @param userId 用户id
     * @return 团队id的集合
     */
    public List<Long> getAffiliationDeptIdsByUserId(Long userId) {
        // 获取子部门
        Long orgId = SecurityUtil.getCurrentOrgId();
        // 获取用户所属部门信息
        List<SysDept> deptList = baseMapper.getOwnerDept(orgId, userId, null);
        if (CollUtil.isEmpty(deptList)) {
            return Lists.newArrayList();
        }
        List<Long> deptIds = deptList.stream().map(SysDept::getDeptId).toList();
        List<SysDept> sysDeptList = baseMapper.selectChildDept(deptIds);
        return sysDeptList.stream().map(SysDept::getDeptId).toList();
    }

    /**
     * 根据用户获取自己所属团队 包含子团队的信息
     *
     * @param userIds 用户id
     * @return 团队id的集合
     */
    public List<Long> getAffiliationDeptIdsByUserIds(List<Long> userIds) {
        // 获取子部门
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取用户所属部门信息
        List<SysDept> deptList = baseMapper.getOwnersDept(user.getOrgId(), userIds, null);
        if (CollUtil.isEmpty(deptList)) {
            return Lists.newArrayList();
        }
        List<Long> deptIds = deptList.stream().map(SysDept::getDeptId).toList();
        List<SysDept> sysDeptList = baseMapper.selectChildDept(deptIds);
        return sysDeptList.stream().map(SysDept::getDeptId).toList();
    }

    /**
     * 获取当前登录人作为部门负责人 以及下属部门所有人员id
     *
     * @param userId 用户id
     * @return 当前用户下的团队用户
     */
    public List<Long> getDeptAndSubDeptUserIds(Long userId) {
        Set<Long> userIds = Sets.newHashSet(userId);
        // 获取用户管辖团队
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<Long> deptIds = getDeptIdsWithSubByUserId(tenantId, orgId, userId);
        if (CollUtil.isEmpty(deptIds)) {
            return Lists.newArrayList(userIds);
        }

        // 根据团队获取所属用户id集合
        userIds.addAll(getUserIdsByDeptIds(deptIds));
        return Lists.newArrayList(userIds);
    }

    /**
     * 获取当前登录人所在部门所有人员id 不包含子部门人员
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @return 当前用户下的团队用户
     */
    public Set<Long> getDeptUserIdsByUserId(Long orgId, Long userId) {
        // 不包含子部门
        Set<Long> userIds = Sets.newHashSet();
        // 获取当前用户所属部门的所有人员id
        userIds.addAll(baseMapper.getUserIdsOwnerDept(orgId, userId));
        return userIds;
    }

    /**
     * 根据部门获取部门下的所属人员id
     *
     * @param deptIds 部门id集合
     * @return 部门下所属员工信息
     */
    public List<Long> getUserIdsByDeptIds(List<Long> deptIds) {
        Set<Long> userIds = Sets.newHashSet();
        List<SysUser> sysUsers = sysUserQueryService.selectUserByDeptIds(deptIds);
        if (CollUtil.isEmpty(sysUsers)) {
            return Lists.newArrayList(userIds);
        }

        // 返回所有用户数据
        Set<Long> deptUserIds = sysUsers.stream()
                .map(SysUser::getUserId)
                .collect(Collectors.toSet());
        userIds.addAll(deptUserIds);
        return Lists.newArrayList(userIds);
    }

    /**
     * 根据部门获取部门下的所属人员id 无租户信息,过滤禁用、删除用户
     *
     * @param deptIds 部门id集合
     * @return 部门下所属员工信息
     */
    public List<Long> getUserIdsByDeptIdsNoTenantId(List<Long> deptIds) {
        return sysUserQueryService.getUserIdsByDeptIdsNoTenantId(deptIds);
    }

    /**
     * 根据用户信息 获取用户所属团队信息
     *
     * @param orgId   组织id
     * @param userIds 用户id集合
     * @return 用户所属团队信息
     */
    public List<SysDept> getDeptByUserIds(Long orgId, List<Long> userIds) {
        if (Objects.isNull(orgId) || CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        List<SysUserDeptRespVo> userDeptByUserIds = baseMapper.getUserDeptByUserIds(orgId, Sets.newHashSet(userIds));
        List<SysDept> result = Lists.newArrayList();
        for (SysUserDeptRespVo sysUserDeptRespVo : userDeptByUserIds) {
            result.addAll(sysUserDeptRespVo.getDepts());
        }
        return result.parallelStream().filter(distinctByDeptId(SysDept::getDeptId)).toList();
    }

    /**
     * 根据用户信息 获取用户所属团队信息
     *
     * @param orgId   组织id
     * @param userIds 用户id集合
     * @return 用户所属团队信息
     */
    public List<SysUserDeptRespVo> getUserDeptByUserIds(Long orgId, Set<Long> userIds) {
        if (Objects.isNull(orgId) || CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getUserDeptByUserIds(orgId, userIds);
    }

    /**
     * 获取当前用户所属部门
     *
     * @return 当前用户所属部门
     */
    @Cacheable(cacheNames = "dept:getOwnerDept",
            keyGenerator = "userIdSimpleKeyGenerator",
            unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysDept>> getOwnerDept() {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        return BaseResult.ofSuccess(baseMapper.getOwnerDept(user.getOrgId(),
                user.getUserId(), EnableDisableEnum.ENABLE.getValue()));
    }

    /**
     * 部门排序
     *
     * @param sysDeptTreeSort 部门排序所需数据
     * @return 是否排序成功
     */
    @CacheEvict(cacheNames = {"dept"}, allEntries = true)
    public BaseResult<Object> sort(CommonTreeSortVo sysDeptTreeSort) {
        List<Long> deptIds = Lists.newArrayList();
        getDeptIds(sysDeptTreeSort.getIdList(), deptIds);
        if (CollUtil.isEmpty(deptIds)) {
            return BaseResult.ofSuccess();
        }

        // 获取所有数据
        List<OrgTreeNode> orgTreeNodes = baseMapper.deptTree(null).stream()
                .filter(dept -> Objects.equals(dept.getOrgId(), sysDeptTreeSort.getOrgId()))
                .toList();
        Map<Long, Long> deptMap = orgTreeNodes.stream()
                .collect(Collectors.toMap(OrgTreeNode::getId, OrgTreeNode::getParentId));

        long count = deptIds.stream().filter(deptId -> !deptMap.containsKey(deptId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_DELETE_NOT_SORT);
        }

        // 排序
        Map<Long, Integer> deptSort = Maps.newHashMap();
        List<SysDept> updateDeptList = getSortDept(sysDeptTreeSort.getIdList(), deptMap, deptSort);

        // 剩余部门排序
        for (Map.Entry<Long, Long> entry : deptMap.entrySet()) {
            Integer sort = deptSort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            SysDept dept = new SysDept();
            dept.setDeptId(entry.getKey());
            dept.setDeptOrder(sort + 1);
            dept.setParentId(entry.getValue());
            updateDeptList.add(dept);

            // 重新设置部门排序信息
            deptSort.put(entry.getValue(), dept.getDeptOrder());
        }

        // 判断部门是否存在重名的
        BaseResult<Object> result = checkDuplicateName(updateDeptList, orgTreeNodes);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 更新数据
        updateBatchById(updateDeptList);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验同一父部门的子部门是否存在同名的
     *
     * @param updateDeptList 更新的部门信息
     * @param orgTreeNodes   所有部门信息
     * @return 是否校验成功
     */
    private BaseResult<Object> checkDuplicateName(List<SysDept> updateDeptList, List<OrgTreeNode> orgTreeNodes) {
        // 名称分组
        Map<Long, String> nameMap =
                orgTreeNodes.stream().collect(Collectors.toMap(OrgTreeNode::getId, OrgTreeNode::getTitle));

        // 按照父节点分组
        Map<Long, List<SysDept>> parentMap =
                updateDeptList.stream().collect(Collectors.groupingBy(SysDept::getParentId));
        for (Map.Entry<Long, List<SysDept>> entry : parentMap.entrySet()) {
            Set<String> names = entry.getValue().stream()
                    .map(dept -> nameMap.get(dept.getDeptId())).collect(Collectors.toSet());
            if (names.size() != entry.getValue().size()) {
                String msg = String.format(AdminErrorCode.DEPT_DUPLICATE_NAME_NOT_SORT.getMessage(),
                        nameMap.getOrDefault(entry.getKey(), "根目录"));
                return BaseResult.ofFail(AdminErrorCode.DEPT_DUPLICATE_NAME_NOT_SORT.getCode(), msg);
            }
        }
        return null;
    }

    /**
     * 获取需要更新的部门信息
     *
     * @param sysDeptSortList 排序的部门信息
     * @param deptMap         所有部门信息
     * @param deptSort        父部门的排序
     * @return 需要更新的部门信息
     */
    private List<SysDept> getSortDept(List<CommonDataVo> sysDeptSortList,
                                      Map<Long, Long> deptMap, Map<Long, Integer> deptSort) {
        List<SysDept> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(sysDeptSortList)) {
            return updateBatch;
        }

        for (int i = 0; i < sysDeptSortList.size(); i++) {
            SysDept dept = new SysDept();
            dept.setDeptId(sysDeptSortList.get(i).getId());
            dept.setParentId(NumberConstants.LONG_ZERO);
            dept.setDeptOrder(i + 1);
            updateBatch.add(dept);

            // 删除数据
            deptMap.remove(dept.getDeptId());

            // 设置排序
            deptSort.put(dept.getParentId(), dept.getDeptOrder());
        }

        // 设置子部门数据
        for (CommonDataVo commonDataVo : sysDeptSortList) {
            updateBatch.addAll(getSortChildDept(commonDataVo, deptMap, deptSort));
        }
        return updateBatch;
    }

    /**
     * 设置子部门信息
     *
     * @param commonDataVo 部门信息
     * @param deptMap      所有部门信息
     * @param deptSort     父部门的排序
     * @return 需要更新的数据
     */
    private Collection<? extends SysDept> getSortChildDept(CommonDataVo commonDataVo,
                                                           Map<Long, Long> deptMap, Map<Long, Integer> deptSort) {
        List<SysDept> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            SysDept dept = new SysDept();
            dept.setDeptId(childList.get(i).getId());
            dept.setParentId(commonDataVo.getId());
            dept.setDeptOrder(i + 1);
            updateBatch.add(dept);

            // 删除数据
            deptMap.remove(dept.getDeptId());

            // 设置排序
            deptSort.put(dept.getParentId(), dept.getDeptOrder());
        }

        // 设置子部门数据
        for (CommonDataVo sysDeptSort : childList) {
            updateBatch.addAll(getSortChildDept(sysDeptSort, deptMap, deptSort));
        }
        return updateBatch;
    }

    /**
     * 获取部门id集合
     *
     * @param sysDeptSortList 部门排序传参信息
     * @param deptIds         部门id集合
     */
    private void getDeptIds(List<CommonDataVo> sysDeptSortList, List<Long> deptIds) {
        if (CollUtil.isEmpty(sysDeptSortList)) {
            return;
        }
        for (CommonDataVo commonDataVo : sysDeptSortList) {
            deptIds.add(commonDataVo.getId());
            getDeptIds(commonDataVo.getChildList(), deptIds);
        }
    }

    public List<SysDeptListVo> getDeptListByIds(Collection<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return CollUtil.newArrayList();
        }
        return baseMapper.getDeptListByIds(deptIds);
    }

    public List<SysDeptListVo> getOrgDeptListVo() {
        return baseMapper.getOrgDeptListVo(SecurityUtil.getUser().getOrgId());
    }

    /**
     * app端邮件获取部门集合
     *
     * @return 部门集合
     */
    public BaseResult<List<SysAppDeptRespVo>> listAppAllDept() {
        List<SysAppDeptRespVo> appDeptRespVos = baseMapper.listAppAllDept(SecurityUtil.getUser().getOrgId());
        List<SysAppDeptRespVo> nodeTree = new ArrayList<>();
        for (SysAppDeptRespVo e : appDeptRespVos) {
            if (NumberUtil.equals(e.getParentId(), NumberConstants.LONG_ZERO)) {
                e.setChildren(getChild(e, appDeptRespVos));
                nodeTree.add(e);
            }
        }
        return BaseResult.ofSuccess(nodeTree);
    }

    /**
     * 校验数据的准确性
     *
     * @param orgId   组织id
     * @param deptIds 部门id集合
     * @return 是否有误
     */
    public BaseResult<Object> checkDeptIds(Long orgId, List<Long> deptIds) {
        if (ObjectUtil.isNull(orgId) || CollUtil.isEmpty(deptIds)) {
            return null;
        }

        // 部门数据校验
        List<SysDept> depts = listByIds(deptIds).stream()
                .filter(dept -> ObjectUtil.equals(dept.getOrgId(), orgId)).toList();
        if (CollUtil.isEmpty(depts) || depts.size() != deptIds.size()) {
            return BaseResult.ofFail(AdminErrorCode.DEPT_ALL_NOT_EXIST);
        }
        return null;
    }

    /**
     * 获取子目录
     *
     * @param node    当前节点对象
     * @param allNode 全部节点
     */
    private List<SysAppDeptRespVo> getChild(SysAppDeptRespVo node, List<SysAppDeptRespVo> allNode) {
        List<SysAppDeptRespVo> list = new ArrayList<>();
        for (SysAppDeptRespVo e : allNode) {
            if (ObjectUtil.equals(e.getParentId(), node.getDeptId())) {
                e.setChildren(getChild(e, allNode));
                list.add(e);
            }
        }
        return list;
    }

    /**
     * 批量修改用户部门
     *
     * @param userIds  用户id集合
     * @param deptIds  部门id集合
     * @param orgId    组织id
     * @param tenantId 租户ID
     */
    public void updateBatchUserDept(List<Long> userIds, List<Long> deptIds, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(userIds) || CollUtil.isEmpty(deptIds)) {
            return;
        }
        // batch 前：按 userId 批量查旧部门 map<userId,Set<deptId>>
        List<SysUserDept> oldRelList = sysUserDeptMapper.selectList(Wrappers.lambdaQuery(SysUserDept.class)
                .in(SysUserDept::getUserId, userIds)
                .eq(SysUserDept::getTenantId, tenantId));
        Map<Long, Set<Long>> oldDeptMap = new HashMap<>();
        for (SysUserDept rel : oldRelList) {
            oldDeptMap.computeIfAbsent(rel.getUserId(), k -> new HashSet<>()).add(rel.getDeptId());
        }

        // 删除当前组织的用户部门信息
        sysUserDeptMapper.deleteUsersDept(userIds, Collections.singletonList(orgId));

        // 新增用户和部门的关系
        List<SysUserDept> insertBatch = Lists.newArrayList();
        for (Long userId : userIds) {
            for (Long deptId : deptIds) {
                SysUserDept sysUserDept = new SysUserDept();
                sysUserDept.setUserId(userId);
                sysUserDept.setDeptId(deptId);
                insertBatch.add(sysUserDept);
                sysUserDept.setTenantId(tenantId);
            }
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            sysUserDeptMapper.insertBatchSomeColumn(insertBatch);
        }

        // batch 写库成功后：批量查新部门 map；对每个用户算 removedDeptIds
        List<SysUserDept> newRelList = sysUserDeptMapper.selectList(Wrappers.lambdaQuery(SysUserDept.class)
                .in(SysUserDept::getUserId, userIds)
                .eq(SysUserDept::getTenantId, tenantId));
        Map<Long, Set<Long>> newDeptMap = new HashMap<>();
        for (SysUserDept rel : newRelList) {
            newDeptMap.computeIfAbsent(rel.getUserId(), k -> new HashSet<>()).add(rel.getDeptId());
        }

        // 构建 items：部门移出或移入任一发生变化都需要处理
        List<SaleQuotaUserChangeItem> allItems = new ArrayList<>();
        Set<Long> userIdSet = new HashSet<>(userIds);
        for (Long userId : userIdSet) {
            Set<Long> oldSet = oldDeptMap.getOrDefault(userId, Collections.emptySet());
            Set<Long> newSet = newDeptMap.getOrDefault(userId, Collections.emptySet());
            Set<Long> removedDeptIds = new HashSet<>(oldSet);
            removedDeptIds.removeAll(newSet);
            Set<Long> addedDeptIds = new HashSet<>(newSet);
            addedDeptIds.removeAll(oldSet);
            if (CollUtil.isNotEmpty(removedDeptIds) || CollUtil.isNotEmpty(addedDeptIds)) {
                SaleQuotaUserChangeItem item = new SaleQuotaUserChangeItem();
                item.setUserId(userId);
                item.setOrgId(orgId);
                item.setRemovedDeptIds(new ArrayList<>(removedDeptIds));
                item.setAddedDeptIds(new ArrayList<>(addedDeptIds));
                allItems.add(item);
            }
        }

        if (CollUtil.isNotEmpty(allItems)) {
            SecurityUserInfo currentUser = SecurityUtil.getUser();
            LocalDateTime actionTime = LocalDateTime.now();
            // 每批最多处理 500 名员工，避免单次归集锁定过多目标记录。
            final int perEventMax = 500;
            int total = allItems.size();
            int start = 0;
            while (start < total) {
                int end = Math.min(start + perEventMax, total);
                List<SaleQuotaUserChangeItem> subItems = allItems.subList(start, end);
                SaleQuotaUserChangeDTO dto = new SaleQuotaUserChangeDTO();
                dto.setActionType(2);
                dto.setActionTime(actionTime);
                dto.setTenantId(tenantId);
                dto.setOperatorId(currentUser.getUserId());
                dto.setItems(new ArrayList<>(subItems));
                applicationEventPublisher.publishEvent(new SaleQuotaUserChangeEvent(this, dto));
                start = end;
            }
        }
    }

    /**
     * 获取部门下的岗位信息和人员信息
     *
     * @return 岗位信息和人员信息
     */
    public BaseResult<SysDeptFindUserVo> getDeptFindUser() {
        SysDeptFindUserVo result = new SysDeptFindUserVo();
        //查询当前租户下未删除未停用的部门
        result.setDept(this.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysDept::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())));
        //查询当前租户下用户加部门信息
        List<SysUserDeptDataVo> userDeptData = baseMapper.listUserByOrgId(SecurityUtil.getUser().getOrgId());
        result.setUserDept(userDeptData);
        //查询当前租户下岗位加部门信息
        List<SysPostDeptDataVo> postList = baseMapper.listPostByOrgId(SecurityUtil.getUser().getOrgId());
        result.setPostDept(postList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取部门下的岗位信息和人员信息，其中人员按当前用户数据权限过滤
     *
     * @return 部门 + 岗位 + 数据权限范围内的人员信息
     */
    public BaseResult<SysDeptFindUserVo> getDeptFindUserByDataScope() {
        SysDeptFindUserVo result = new SysDeptFindUserVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        result.setDept(this.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, user.getOrgId())
                .eq(SysDept::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())));
        List<SysUserDeptDataVo> userDeptData = baseMapper.listUserByOrgId(user.getOrgId());
        // 人员按系统数据权限过滤（最大权限时接口返回组织全部用户，等价于不过滤）
        Set<Long> scopeUserIds = SpringUtil.getBean(SysRoleDataPermissionService.class)
                .getCurrentUserAuthScopeUserIds(user);
        if (CollUtil.isEmpty(scopeUserIds)) {
            userDeptData = Collections.emptyList();
        } else {
            userDeptData = userDeptData.stream()
                    .filter(item -> scopeUserIds.contains(item.getUserId()))
                    .collect(Collectors.toList());
        }
        result.setUserDept(userDeptData);
        List<SysPostDeptDataVo> postList = baseMapper.listPostByOrgId(user.getOrgId());
        result.setPostDept(postList);
        return BaseResult.ofSuccess(result);
    }

    public List<SysUserDeptRespVo> deptByUserIds(List<Long> userIds) {
        return baseMapper.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), Sets.newHashSet(userIds));
    }

    /**
     * 根据部门id获取部门、部门的负责人以及人员所在的岗位信息(人员必须在岗位中存在且岗位所属本部门)
     *
     * @param deptIdList 部门id集合
     */
    public List<SysUserDeptPostRespVo> getDeptLeaderPostByDeptIdsIgnoreOrgId(List<Long> deptIdList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getDeptLeaderPostByDeptIdsIgnoreOrgId(deptIdList);
    }

    /**
     * 根据部门id获取部门、部门的负责人
     *
     * @param deptIdList 部门id集合
     */
    public List<SysUserDeptPostRespVo> getDeptLeaderByDeptIdsIgnoreOrgId(List<Long> deptIdList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getDeptLeaderByDeptIdsIgnoreOrgId(deptIdList);
    }

    /**
     * 根据部门获取启用部门及部门启用人员信息
     *
     * @param deptIdList 部门集合
     */
    public List<SysDeptUserRespVo> getDeptAndUserByDeptIdsIgnoreOrgId(List<Long> deptIdList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getDeptAndUserByDeptIdsIgnoreOrgId(deptIdList);
    }

    /**
     * 根据部门获取已启用的部门信息
     *
     * @param deptIdList 部门id集合
     * @return 已启用的部门信息
     */
    public List<SysDept> getEnableDeptByDeptIds(List<Long> deptIdList) {
        if (CollUtil.isEmpty(deptIdList)) {
            return Lists.newArrayList();
        }

        return baseMapper.getEnableDeptByDeptIds(deptIdList);
    }

    /**
     * 根据组织id获取所有部门信息
     *
     * @param orgId 组织id
     * @return 当前组织下的所有部门
     */
    public List<SysDept> getAllDept(Long orgId) {
        if (Objects.isNull(orgId)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<SysDept> queryWrapper = new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, orgId);
        return list(queryWrapper);
    }

    public BaseResult<List<PerfSchemeExamCandidate>> getDeptHead(List<Long> deptIds) {
        List<PerfSchemeExamCandidate> userIdNames = baseMapper.getDeptHeadById(deptIds);
        return BaseResult.ofSuccess(userIdNames);
    }

    List<DownListVo> getDeptNoTenantByOrgId(Long orgId) {
        return baseMapper.getDeptNoTenantByOrgId(orgId);
    }

    public BaseResult<List<UserIdName>> personFunnel(SysDeptReqVo deptReqVo) {
        List<UserIdName> funnel = baseMapper.personFunnel(deptReqVo);
        return BaseResult.ofSuccess(funnel);
    }

    public BaseResult<List<DeptIdName>> superiorDeptFunnel(SysDeptReqVo deptReqVo) {
        List<DeptIdName> funnel = baseMapper.superiorDeptFunnel(deptReqVo);
        return BaseResult.ofSuccess(funnel);
    }

    public List<SysDept> getParentDepts(List<Long> deptIds) {
        return baseMapper.selectParentDept(deptIds);
    }

    public List<DownListVo> getAllChildrenDepts(Long deptId, Long orgId) {
        return baseMapper.getAllChildrenDepts(deptId, orgId);
    }

    public List<Long> getAllChildrenDeptIds(Long deptId, Long orgId) {
        return baseMapper.getAllChildrenDeptIds(deptId, orgId);
    }

    public List<TreeNode> getDeptTreeByDeptIds(List<Long> deptIds) {
        List<TreeNode> tree = baseMapper.getDeptTreeByDeptIds(deptIds);
        if (CollUtil.isEmpty(tree)) {
            return Lists.newArrayList();
        }
        return ForestNodeMerger.merge(tree);
    }

    public List<SysUserDeptDataVo> listUserByOrgIdForHr(Long orgId) {
        return baseMapper.listUserByOrgIdForHr(orgId);
    }

    public List<SysDept> selectDeletedDept(Long orgId) {
        return baseMapper.selectDeletedDept(orgId);
    }

}
