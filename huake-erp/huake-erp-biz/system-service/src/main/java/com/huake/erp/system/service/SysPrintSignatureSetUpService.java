package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysPrintSignatureSetUp;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.vo.resp.SysPrintSignatureSetUpRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysPrintSignatureSetUpMapper;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserElectronicSignVo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 审核签名表 服务实现类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Service
public class SysPrintSignatureSetUpService extends ServiceImpl<SysPrintSignatureSetUpMapper, SysPrintSignatureSetUp> {

    @Resource
    private SysRuleBillService sysRuleBillService;

    @Resource
    private SysUserService userService;

    @Resource
    private SysAccountService sysAccountService;

    /**
     * 查询审核签名
     *
     * @param request 请求对象
     * @return 审核签名列表
     */
    public BaseResult<List<SysPrintSignatureSetUpRespVo>> get(HttpServletRequest request) {

        return BaseResult.ofSuccess(getByPrintSignatureSetUp(request));
    }

    /**
     * 设置审核签名
     *
     * @param sysPrintSignatureSetUpList 审核签名
     * @param request                    请求对象
     * @return 设置结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> set(List<SysPrintSignatureSetUp> sysPrintSignatureSetUpList, HttpServletRequest request) {
        if (CollUtil.isEmpty(sysPrintSignatureSetUpList)) {
            return BaseResult.ofFail(AdminErrorCode.APPROVAL_SIGNATURE_SETTING_CANNOT_BE_EMPTY);
        }
        List<Long> userIds = sysPrintSignatureSetUpList.stream().map(SysPrintSignatureSetUp::getSignatureUserId).toList();
        if (CollUtil.isEmpty(userIds) || userIds.size() != sysPrintSignatureSetUpList.size()) {
            return BaseResult.ofFail(AdminErrorCode.APPROVAL_USER_CANNOT_BE_EMPTY);
        }
        List<SysUserElectronicSignVo> users = userService.getElectronicSignVos(userIds);
        if (CollUtil.isEmpty(users)) {
            return BaseResult.ofFail(AdminErrorCode.APPROVAL_USER_IS_DISABLED);
        }
        Set<String> names = users.stream().filter(user ->
                Objects.isNull(user.getElectronicSignature())).map(SysUserElectronicSignVo::getRealName).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(names)) {
            return BaseResult.ofFailWithArgs(PopErrorCode.ELECTRONIC_SIGNATURE_NOT_SET, CollUtil.join(names, StrPool.COMMA));
        }
        SysRuleBill bill = sysRuleBillService.getByMenuId(request);
        if (Objects.isNull(bill)) {
            return BaseResult.ofSuccess();
        }

        List<SysPrintSignatureSetUpRespVo> printSignatureSetUpList = getByPrintSignatureSetUp(request);
        Map<Integer, Long> signatureTypeMap = printSignatureSetUpList.stream()
                .collect(Collectors.toMap(SysPrintSignatureSetUpRespVo::getSignatureType, SysPrintSignatureSetUpRespVo::getSignatureSetUpId,
                        (k1, k2) -> k1));

        // 获取历史数据 设置主键id
        SecurityUserInfo user = SecurityUtil.getUser();
        for (SysPrintSignatureSetUp sysPrintSignatureSetUp : sysPrintSignatureSetUpList) {
            sysPrintSignatureSetUp.setSignatureSetUpId(signatureTypeMap.get(sysPrintSignatureSetUp.getSignatureType()));
            sysPrintSignatureSetUp.setUserId(user.getUserId());
            sysPrintSignatureSetUp.setOrgId(user.getOrgId());
            sysPrintSignatureSetUp.setBillId(bill.getId());
        }

        // 批量新增
        List<SysPrintSignatureSetUp> insertBatch = sysPrintSignatureSetUpList.stream()
                .filter(sysPrintSignatureSetUp -> Objects.isNull(sysPrintSignatureSetUp.getSignatureSetUpId()))
                .toList();
        if (CollUtil.isNotEmpty(insertBatch)) {
            baseMapper.insertBatchSomeColumn(insertBatch);
        }

        // 批量修改
        List<SysPrintSignatureSetUp> updateBatch = sysPrintSignatureSetUpList.stream()
                .filter(sysPrintSignatureSetUp -> Objects.nonNull(sysPrintSignatureSetUp.getSignatureSetUpId()))
                .toList();
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }

        // 删除没有传的数据
        List<Integer> existsSignatureTypeList = sysPrintSignatureSetUpList.stream().map(SysPrintSignatureSetUp::getSignatureType)
                .toList();
        List<Long> removeIds = printSignatureSetUpList.stream()
                .filter(sysPrintSignatureSetUp -> !existsSignatureTypeList.contains(sysPrintSignatureSetUp.getSignatureType()))
                .map(SysPrintSignatureSetUpRespVo::getSignatureSetUpId)
                .toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            baseMapper.logicBatchDelete(removeIds);
        }
        return BaseResult.ofSuccess();
    }

    private List<SysPrintSignatureSetUpRespVo> getByPrintSignatureSetUp(HttpServletRequest request) {
        SysRuleBill bill = sysRuleBillService.getByMenuId(request);
        if (Objects.isNull(bill)) {
            return Lists.newArrayList();
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.getByPrintSignatureSetUp(bill.getId(), user.getUserId(), user.getOrgId());
    }

    /**
     * 查询单据设置的审核签名人员
     *
     * @param billId 单据类型ID
     * @param orgId  组织ID
     * @return #{@link SysPrintSignatureSetUp}
     */
    public List<SysPrintSignatureSetUp> getPrintSignature(Long billId, Long orgId) {
        return baseMapper.getPrintSignature(billId, orgId);
    }


    public BaseResult<String> check(Long userId) {
        SysUser user = userService.getById(userId);
        if (Objects.isNull(user)) {
            return BaseResult.ofFail(AdminErrorCode.APPROVAL_USER_IS_DISABLED);
        }
        SysAccount sysAccount = sysAccountService.getAccountByUserId(userId);
        if (Objects.isNull(sysAccount) || Objects.isNull(sysAccount.getElectronicSignature())) {
            return BaseResult.ofFail(PopErrorCode.ELECTRONIC_SIGNATURE_NOT_SET);
        }
        return BaseResult.ofSuccess();
    }
}
