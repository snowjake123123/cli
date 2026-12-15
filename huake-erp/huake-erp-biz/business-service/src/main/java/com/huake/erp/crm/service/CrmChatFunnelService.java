package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmChatMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmChatFunnelEsService;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户沟通漏斗服务类
 *
 * @author heyangyang
 * @since 2025-12-03
 */

@Service
public class CrmChatFunnelService extends ServiceImpl<CrmChatMapper, CrmCustomerBase> {

    @Resource
    private CrmChatService crmChatService;
    @Resource
    private CrmConflictFunnelService crmConflictFunnelService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmChatFunnelEsService crmChatFunnelEsService;
    @Resource
    private CrmCommonService crmCommonService;

    /**
     * 动态漏斗分管人获取
     *
     * @param queryVo 请求参数
     * @return 返回分管人数据
     */
    public BaseResult<Page<SysUser>> funnelUser(CrmChatPageReqVo queryVo) {
        // 如果有值直接从冲突查询获取数据
        if (StringUtils.isNotBlank(queryVo.getKeyword())) {
            CrmCustomerConflictReqVo conflictReqVo = crmChatService.getConflictReqVo(queryVo);
            return crmConflictFunnelService.funnelUser(conflictReqVo);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取当前权限范围内的分管人数据
        crmChatService.setParams(queryVo, null, user);

        Integer otherCustomerCount = 0;
        List<String> allUserIdList;
        if (dictTypeService.selectEsEnabledDictData()) {
            allUserIdList = crmChatFunnelEsService.selectPrivateUserId(queryVo, false);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = crmChatFunnelEsService.countOtherCustomerCount(queryVo, false);
        } else {
            allUserIdList = baseMapper.selectPrivateAndOpenUserId(queryVo);
        }
        if (otherCustomerCount > 0) {
            allUserIdList.add(StringUtils.EMPTY);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(queryVo, allUserIdList));
    }

    /**
     * 动态漏斗部门获取
     *
     * @param reqVo 获取部门参数
     * @return 返回部门数据
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmChatPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 如果有值直接从冲突查询获取数据
        if (StringUtils.isNotBlank(reqVo.getKeyword())) {
            CrmCustomerConflictReqVo conflictReqVo = crmChatService.getConflictReqVo(reqVo);
            return crmConflictFunnelService.funnelDept(conflictReqVo);
        }

        // 获取当前权限范围内的分管人数据
        crmChatService.setParams(reqVo, null, user);
        // 获取当前权限范围内的分管人数据
        List<String> allUserIdList;
        List<String> allDeptIdList;

        if (dictTypeService.selectEsEnabledDictData()) {
            // 获取私海客户的分管人 根据分管人获取部门信息
            allUserIdList = crmChatFunnelEsService.selectPrivateUserId(reqVo, false);
            // 获取公海客户的部门信息
            allDeptIdList = crmChatFunnelEsService.selectOpenDeptId(reqVo, false);
        } else {
            allUserIdList = baseMapper.selectPrivateAndOpenUserId(reqVo);
            // 获取公海客户的部门信息
            allDeptIdList = baseMapper.selectOpenDeptId(reqVo);
        }

        // 获取所有的部门信息
        if (CollUtil.isNotEmpty(allUserIdList)) {
            List<Long> userIdList = allUserIdList.stream().filter(StringUtils::isNotBlank).map(Long::parseLong).toList();
            List<SysDept> deptIds = sysDeptService.getDeptByUserIds(user.getOrgId(), userIdList);
            allDeptIdList.addAll(deptIds.stream().map(SysDept::getDeptId).map(String::valueOf).toList());
        }
        return BaseResult.ofSuccess(crmCommonService.getPageDeptDeptIdResult(reqVo, allDeptIdList));
    }
}
