package com.huake.erp.edm.clue.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bo.dto.BoCluePromptDto;
import com.huake.erp.bo.entity.BoCluePrompt;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.clue.dao.BoCluePromptMapper;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @Author: rex
 * @Description: 线索快捷提示语表 impl
 * @Date: 2025-03-05
 */
@Service("boCluePromptService")
public class BoCluePromptService extends ServiceImpl<BoCluePromptMapper, BoCluePrompt> {

    public List<BoCluePrompt> list() {
        SecurityUserInfo user = SecurityUtil.getUser();
        BoCluePrompt defaultPrompt = baseMapper.selectDefaultPrompt(user.getUserId(), user.getOrgId());
        if (Objects.isNull(defaultPrompt)) {
            BoCluePromptDto dto = new BoCluePromptDto();
            dto.setId(IdWorker.getId());
            dto.setPromptContent("未接听电话");
            dto.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
            dto.setUpdateTime(new Date());
            dto.setCreateTime(new Date());
            dto.setCreateBy(user.getUserId());
            dto.setUpdateBy(user.getUserId());
            dto.setOrgId(user.getOrgId());
            dto.setTenantId(user.getTenantId());
            baseMapper.insertBatch(Lists.newArrayList(dto.toEntity()));
        }
        return getPromptsByCreate(user.getUserId(), user.getOrgId());
    }

    public void save(BoCluePromptDto dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BoCluePrompt> boCluePrompts = getPromptsByCreate(user.getUserId(), user.getOrgId());
        if (boCluePrompts.size() >= NumberConstants.TEN) {
            throw new ServiceException(EdmErrorCode.MAXIMUM_NUMBER_QUICK_PROMPTS_CHECK);
        }
        dto.setId(IdWorker.getId());
        dto.setCreateBy(user.getUserId());
        dto.setUpdateBy(user.getUserId());
        dto.setOrgId(user.getOrgId());
        dto.setTenantId(user.getTenantId());
        baseMapper.insert(dto.toEntity());
    }

    public void delete(List<Long> ids) {
        removeByIds(ids);
    }

    public List<BoCluePrompt> getPromptsByCreate(Long createBy, Long orgId) {
        return list(new LambdaQueryWrapper<BoCluePrompt>().eq(BoCluePrompt::getCreateBy, createBy)
                .eq(BoCluePrompt::getOrgId, orgId));
    }
}
