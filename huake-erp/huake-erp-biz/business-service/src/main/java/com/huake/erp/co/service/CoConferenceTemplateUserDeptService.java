package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoConferenceTemplateUserDeptMapper;
import com.huake.erp.co.entity.CoConferenceTemplateUserDept;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 模板与参与人关联表 服务实现类
 *
 * @author lw
 * @date 2024/10/29
 */
@Service
public class CoConferenceTemplateUserDeptService extends ServiceImpl<CoConferenceTemplateUserDeptMapper, CoConferenceTemplateUserDept> {

    @Resource
    private SysUserQueryService sysUserQueryService;

    public void saveParticipant(List<CoConferenceTemplateUserDept> templateUserDepts, Long templateId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(templateUserDepts)) {
            return;
        }
        Set<Long> userIds = templateUserDepts.stream().map(CoConferenceTemplateUserDept::getUserId).collect(Collectors.toSet());
        Map<Long, String> userIdNameMap = sysUserQueryService.getUserIdNameMapByUserIds(Lists.newArrayList(userIds));
        for (CoConferenceTemplateUserDept templateUserDept : templateUserDepts) {
            templateUserDept.setId(IdWorker.getId());
            templateUserDept.setTemplateId(templateId);
            templateUserDept.setOrgId(user.getOrgId());
            templateUserDept.setTenantId(user.getTenantId());
            templateUserDept.setUserName(userIdNameMap.getOrDefault(templateUserDept.getUserId(), null));
        }
        baseMapper.saveBatchSql(templateUserDepts);
    }

    public void deleteByTemplateIds(List<Long> templateIds, Long orgId) {
        baseMapper.deleteByTemplateIds(templateIds, orgId);
    }

    /**
     * 查询会议模板参与人列表
     *
     * @param templateIds 会议模板id列表
     * @return {@link List }<{@link CoTaskParticipant }>
     */
    public List<CoConferenceTemplateUserDept> selectListByTemplateIds(List<Long> templateIds, Long orgId) {
        return baseMapper.selectListByTemplateIds(templateIds, orgId);
    }
}
