package com.huake.erp.business.service.inq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqParticipantConfigMapper;
import com.huake.erp.business.dto.InqUserParticipantDto;
import com.huake.erp.business.entity.inq.InqParticipantConfig;
import com.huake.erp.business.vo.req.InqParticipantConfigVo;
import com.huake.erp.business.vo.resp.InqParticipantUserVo;
import com.huake.erp.business.vo.resp.InqUserParticipantVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 询价单参与人配置表(InqParticipantConfig)表服务接口
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Service
public class InqParticipantConfigService extends ServiceImpl<InqParticipantConfigMapper, InqParticipantConfig> {

    /**
     * 配置参与人（先删除该用户的所有配置，再批量新增）
     *
     * @param vo 参与人配置VO
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean configParticipants(InqParticipantConfigVo vo) {
        if (vo == null || vo.getUserIds() == null || vo.getUserIds().isEmpty()) {
            return true;
        }

        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Long currentUserId = userInfo.getUserId();
        Long tenantId = userInfo.getTenantId();
        Long orgId = userInfo.getOrgId();
        List<Long> userIds = vo.getUserIds();

        // 1. 删除这些用户的所有参与人配置
        LambdaQueryWrapper<InqParticipantConfig> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.in(InqParticipantConfig::getUserId, userIds);
        this.remove(deleteWrapper);

        // 2. 批量新增新的参与人配置
        List<Long> participantIds = vo.getParticipantIds();
        if (participantIds != null && !participantIds.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            List<InqParticipantConfig> insertList = new ArrayList<>();
            for (Long userId : userIds) {
                if (userId == null) {
                    continue;
                }
                for (Long participantId : participantIds) {
                    if (participantId == null) {
                        continue;
                    }
                    InqParticipantConfig config = new InqParticipantConfig();
                    config.setUserId(userId);
                    config.setParticipantId(participantId);
                    config.setOrgId(orgId);
                    config.setTenantId(tenantId);
                    config.setCreateBy(currentUserId);
                    config.setCreateTime(now);
                    insertList.add(config);
                }
            }
            if (!insertList.isEmpty()) {
                return this.saveBatch(insertList);
            }
        }
        return true;
    }

    /**
     * 根据用户ID查询参与人列表
     *
     * @param userId 用户ID
     * @return 参与人用户信息列表
     */
    public List<InqParticipantUserVo> getParticipantsByUserId(Long userId) {
        return this.baseMapper.selectParticipantUsersByUserId(userId);
    }

    /**
     * 根据用户ID列表批量查询参与人列表
     *
     * @param userIds 用户ID列表
     * @return 用户参与人关系列表（每个用户对应多个参与人）
     */
    public List<InqUserParticipantVo> getParticipantsByUserIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        // 查询扁平化的DTO列表
        List<InqUserParticipantDto> dtoList = this.baseMapper.selectParticipantUsersByUserIds(userIds);
        if (dtoList == null || dtoList.isEmpty()) {
            return new ArrayList<>();
        }
        // 按userId分组
        Map<Long, List<InqUserParticipantDto>> groupedMap = dtoList.stream()
                .collect(Collectors.groupingBy(InqUserParticipantDto::getUserId));
        // 转换为VO列表
        List<InqUserParticipantVo> result = new ArrayList<>();
        for (Map.Entry<Long, List<InqUserParticipantDto>> entry : groupedMap.entrySet()) {
            InqUserParticipantVo vo = new InqUserParticipantVo();
            vo.setUserId(entry.getKey());
            List<InqUserParticipantVo.ParticipantInfo> participants = entry.getValue().stream()
                    .map(dto -> {
                        InqUserParticipantVo.ParticipantInfo info = new InqUserParticipantVo.ParticipantInfo();
                        info.setParticipantId(dto.getParticipantId());
                        info.setParticipantName(dto.getParticipantName());
                        return info;
                    })
                    .collect(Collectors.toList());
            vo.setParticipants(participants);
            result.add(vo);
        }
        return result;
    }
}
