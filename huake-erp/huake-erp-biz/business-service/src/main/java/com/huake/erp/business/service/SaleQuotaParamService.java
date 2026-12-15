package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.SaleQuotaParamMapper;
import com.huake.erp.business.entity.SaleQuotaParam;
import com.huake.erp.business.vo.req.SaleQuotaParamEditVo;
import com.huake.erp.business.vo.req.SaleQuotaParamReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaParamPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SaleQuotaParamService extends ServiceImpl<SaleQuotaParamMapper, SaleQuotaParam> {
    @Resource
    private SaleQuotaParamCalService saleQuotaParamCalService;
    @Resource
    private ReceivedDataService receivedDataService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 批量保存、更新、删除目标参数
     *
     * @param saleQuotaParamEditVo 目标参数列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveOrUpdateAndCal(SaleQuotaParamEditVo saleQuotaParamEditVo) {
        // 保存数据
        List<SaleQuotaParam> saveParams = saleQuotaParamEditVo.getSaveParams();
        Integer thisYear = saleQuotaParamEditVo.getYear();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isNotEmpty(saveParams)) {
            List<Long> userIds = saveParams.stream().map(SaleQuotaParam::getUserId).collect(Collectors.toList());
            // 查询员工入职时间
            Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(userIds);
            saveParams = checkAndBuildParams(saveParams, thisYear, userMap, user.getOrgId());
            if (CollUtil.isNotEmpty(saveParams)) {
                this.saveBatch(saveParams);
                saleQuotaParamCalService.calAndSaveQuota(saveParams, OperateTypeEnum.ADD, userMap, user);
            }
        }
        List<SaleQuotaParam> updateParams = saleQuotaParamEditVo.getUpdateParams();
        if (CollUtil.isNotEmpty(updateParams)) {
            List<Long> userIds = updateParams.stream().map(SaleQuotaParam::getUserId).collect(Collectors.toList());
            // 查询员工入职时间
            Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(userIds);
            updateParams = checkAndBuildParams(updateParams, thisYear, userMap, user.getOrgId());
            if (CollUtil.isNotEmpty(updateParams)) {
                this.updateBatchById(updateParams);
                saleQuotaParamCalService.calAndSaveQuota(updateParams, OperateTypeEnum.EDIT, userMap, user);
            }
        }
        List<SaleQuotaParam> deleteParams = saleQuotaParamEditVo.getDeleteParams();
        if (CollUtil.isNotEmpty(deleteParams)) {
            this.removeByIds(deleteParams);
            saleQuotaParamCalService.calAndSaveQuota(deleteParams, OperateTypeEnum.DEL, null, user);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询目标参数列表
     *
     * @param year 年份
     * @return {@link List }<{@link SaleQuotaParamPageRespVo }>
     */
    public List<SaleQuotaParamPageRespVo> getList(Integer year) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<SaleQuotaParamPageRespVo> saleQuotaParamPageRespVos = baseMapper.getList(year, orgId);
        if (CollUtil.isNotEmpty(saleQuotaParamPageRespVos)) {
            Integer lastYear = year - 1;
            List<Long> userIds = saleQuotaParamPageRespVos.stream().map(SaleQuotaParamPageRespVo::getUserId).distinct().collect(Collectors.toList());
            List<Long> deptIds = saleQuotaParamPageRespVos.stream().map(SaleQuotaParamPageRespVo::getDeptId).distinct().collect(Collectors.toList());
            // 员工信息
            List<SaleQuotaParamVo> saleQuotaParamVos = baseMapper.getUserSeniority(userIds, orgId);
            Map<Long, SaleQuotaParamVo> saleQuotaParamVoMap = new HashMap<>();
            if (CollUtil.isNotEmpty(saleQuotaParamVos)) {
                saleQuotaParamVoMap = saleQuotaParamVos.stream().collect(Collectors.toMap(SaleQuotaParamVo::getUserId, Function.identity(), (v1, v2) -> v1));
            }
            // 获取销售上一年业绩总额
            Date lastYearFirstDay = DateUtil.parseDate(lastYear + "-01-01");
            Map<String, BigDecimal> lastYearSalesMap = receivedDataService.queryReceivedAmountGroupByDeptAndUser(orgId, lastYearFirstDay, userIds, deptIds);
            for (SaleQuotaParamPageRespVo saleQuotaParamPageRespVo : saleQuotaParamPageRespVos) {
                Long userId = saleQuotaParamPageRespVo.getUserId();
                Long deptId = saleQuotaParamPageRespVo.getDeptId();
                String key = userId + "_" + deptId;
                if (lastYearSalesMap.containsKey(key)) {
                    saleQuotaParamPageRespVo.setLastYearReceiveTotal(lastYearSalesMap.get(key));
                }
                if (saleQuotaParamVoMap.containsKey(userId)) {
                    SaleQuotaParamVo saleQuotaParamVo = saleQuotaParamVoMap.get(userId);
                    // 计算司龄（月）
                    if (Objects.isNull(saleQuotaParamVo.getHireDate())) {
                        continue;
                    }
                    Integer seniorityMonths = saleQuotaParamCalService.calculateSeniorityMonths(saleQuotaParamVo.getHireDate(), year);
                    if (Objects.isNull(seniorityMonths)) {
                        continue;
                    }
                    saleQuotaParamPageRespVo.setSeniorityMonths(seniorityMonths);
                    saleQuotaParamPageRespVo.setLastJobMonths(Math.min(seniorityMonths, NumberConstants.TWELVE));
                }
            }
        }
        return saleQuotaParamPageRespVos;
    }

    /**
     * 检查目标参数是否以及设置
     *
     * @param year 年份
     * @return boolean
     */
    public boolean check(Integer year) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        return baseMapper.selectCount(new LambdaQueryWrapper<SaleQuotaParam>().eq(SaleQuotaParam::getYear, year).eq(SaleQuotaParam::getOrgId, orgId)) > 0;
    }

    /**
     * 通过用户id查询用户信息（包含司龄）
     *
     * @param reqVo 查询参数
     * @return {@link List }<{@link SaleQuotaParamVo }>
     */
    public List<SaleQuotaParamVo> getUserSeniority(SaleQuotaParamReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<SysUserDept> userDeptIds = reqVo.getUserDeptIds();
        List<Long> userIds = userDeptIds.stream().map(SysUserDept::getUserId).distinct().collect(Collectors.toList());
        // 员工信息
        List<SaleQuotaParamVo> saleQuotaParamVos = baseMapper.getUserSeniority(userIds, orgId);
        if (CollUtil.isEmpty(saleQuotaParamVos)) {
            throw new ServiceException(AuthErrorCode.USER_NOT_EXIST);
        }
        // 先批量确认员工当前启用状态和部门归属，避免离职或调岗后的旧参数重新生成目标
        Map<Long, Set<Long>> currentUserDeptMap = sysDeptService
                .getUserDeptByUserIds(orgId, new HashSet<>(userIds))
                .stream()
                .collect(Collectors.toMap(SysUserDeptRespVo::getUserId,
                        item -> item.getDepts().stream().map(SysDept::getDeptId).collect(Collectors.toSet()),
                        (left, right) -> {
                            left.addAll(right);
                            return left;
                        }));
        Map<Long, SaleQuotaParamVo> saleQuotaParamVoMap = saleQuotaParamVos.stream().collect(Collectors.toMap(SaleQuotaParamVo::getUserId, Function.identity(), (v1, v2) -> v1));
        Integer thisYear = reqVo.getYear();
        Integer lastYear = thisYear - 1;
        List<Long> deptIds = userDeptIds.stream().map(SysUserDept::getDeptId).distinct().collect(Collectors.toList());
        // 获取销售上一年业绩总额
        Date lastYearFirstDay = DateUtil.parseDate(lastYear + "-01-01");
        Map<String, BigDecimal> lastYearSalesMap = receivedDataService.queryReceivedAmountGroupByDeptAndUser(orgId, lastYearFirstDay, userIds, deptIds);
        List<SaleQuotaParamVo> result = new ArrayList<>();
        for (SysUserDept userDeptId : userDeptIds) {
            Long userId = userDeptId.getUserId();
            Long deptId = userDeptId.getDeptId();
            if (!saleQuotaParamVoMap.containsKey(userId)) {
                continue;
            }
            SaleQuotaParamVo saleQuotaParamVo = saleQuotaParamVoMap.get(userId);
            if (saleQuotaParamVo.getUserStatus().equals(EnableDisableEnum.ENABLE.getValue()) && currentUserDeptMap.containsKey(userId)) {
                Set<Long> currentDeptIds = currentUserDeptMap.get(userId);
                if (!currentDeptIds.contains(deptId)) {
                    saleQuotaParamVo.setStatus(2);
                }
            }
            saleQuotaParamVo.setDeptId(deptId);
            String key = userId + "_" + deptId;
            if (lastYearSalesMap.containsKey(key)) {
                saleQuotaParamVo.setLastYearReceiveTotal(lastYearSalesMap.get(key));
            }
            // 计算司龄（月）
            if (Objects.nonNull(saleQuotaParamVo.getHireDate())) {
                Integer seniorityMonths = saleQuotaParamCalService.calculateSeniorityMonths(saleQuotaParamVo.getHireDate(), reqVo.getYear());
                if (Objects.nonNull(seniorityMonths)) {
                    saleQuotaParamVo.setSeniorityMonths(seniorityMonths);
                    saleQuotaParamVo.setLastJobMonths(Math.min(seniorityMonths, NumberConstants.TWELVE));
                }
            }
            result.add(saleQuotaParamVo);
        }
        return result;
    }

    private boolean checkUserSeniority(int thisYear, Date hireDate) {
        if (Objects.nonNull(hireDate)) {
            int hireYear = DateUtil.year(hireDate);
            return hireYear <= thisYear;
        }
        return true;
    }

    private List<SaleQuotaParam> checkAndBuildParams(List<SaleQuotaParam> params, Integer thisYear, Map<Long, SysUser> userHireDateMap, Long orgId) {
        List<SaleQuotaParam> resultParams = new ArrayList<>();
        for (SaleQuotaParam param : params) {
            param.setOrgId(orgId);
            if (userHireDateMap.containsKey(param.getUserId())) {
                SysUser sysUser = userHireDateMap.get(param.getUserId());
                if (!checkUserSeniority(thisYear, sysUser.getHireDate())) {
                    continue;
                }
            }
            resultParams.add(param);
        }
        return resultParams;
    }

    public List<SaleQuotaParam> getParamByIds(Integer year, List<Long> paramIds, Long orgId) {
        return baseMapper.selectList(new LambdaQueryWrapper<SaleQuotaParam>()
                .eq(SaleQuotaParam::getYear, year)
                .in(SaleQuotaParam::getId, paramIds)
                .eq(SaleQuotaParam::getOrgId, orgId));
    }
}
