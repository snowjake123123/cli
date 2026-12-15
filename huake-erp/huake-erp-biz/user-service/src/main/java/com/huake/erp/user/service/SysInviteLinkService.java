package com.huake.erp.user.service;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysInviteLinkMapper;
import com.huake.erp.user.entity.SysInviteLink;
import com.huake.erp.user.vo.req.SysInviteLinkGenerateVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class SysInviteLinkService extends ServiceImpl<SysInviteLinkMapper, SysInviteLink> {
    public SysInviteLink generate(SysInviteLinkGenerateVo inviteLinkGenerateVo, HttpServletRequest request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long orgId = inviteLinkGenerateVo.getOrgId();
        if (Objects.isNull(orgId)) {
            orgId = user.getOrgId();
        }
        Integer type = inviteLinkGenerateVo.getType();
        Date now = new Date();
        DateTime planExpirationTime = DateUtil.offsetHour(now, 2);
        SysInviteLink sysInviteLink = getValidInviteLinksByType(type, userId, orgId);
        if (Objects.isNull(sysInviteLink)) {
            SysInviteLink insertLink = new SysInviteLink();
            long id = IdWorker.getId();
            insertLink.setId(id);
            String currentDomain = getCurrentDomain(request);
            String url = currentDomain + "/register?id=" + id;
            insertLink.setLink(url);
            insertLink.setType(type);
            insertLink.setOrgId(orgId);
            insertLink.setIsTenantAdmin(user.getIsTenantAdmin());
            insertLink.setExpirationTime(planExpirationTime);
            baseMapper.insert(insertLink);
            return insertLink;
        } else {
            if (sysInviteLink.getExpirationTime().before(now)) {
                // 先删除
                baseMapper.deleteById(sysInviteLink.getId());
                // 后新增
                SysInviteLink insertLink = new SysInviteLink();
                long id = IdWorker.getId();
                insertLink.setId(id);
                String currentDomain = getCurrentDomain(request);
                String url = currentDomain + "/register?id=" + id;
                insertLink.setLink(url);
                insertLink.setType(type);
                insertLink.setOrgId(orgId);
                insertLink.setIsTenantAdmin(user.getIsTenantAdmin());
                insertLink.setExpirationTime(planExpirationTime);
                baseMapper.insert(insertLink);
                return insertLink;
            }
            return sysInviteLink;
        }
    }

    /**
     * 根据ID查询邀请链接
     *
     * @param id 主键ID
     * @return 邀请链接实体
     */
    public SysInviteLink getInviteLinkById(Long id) {
        return baseMapper.selectById(id);
    }

    public SysInviteLink checkExists(Long id) {
        SysInviteLink sysInviteLink = baseMapper.selectById(id);
        if (Objects.isNull(sysInviteLink)) {
            throw new ServiceException(UserErrorCode.INVITE_LINK_NOT_EXIST);
        }
        return sysInviteLink;
    }

    /**
     * 根据类型查询邀请链接
     *
     * @param type 类型:1-二维码 2-链接
     * @return 邀请链接列表
     */
    public SysInviteLink getValidInviteLinksByType(Integer type, Long userId, Long orgId) {
        return baseMapper.getValidInviteLinksByType(type, userId, orgId);
    }

    /**
     * 根据组织ID查询邀请链接
     *
     * @param orgId 组织ID
     * @return 邀请链接列表
     */
    public List<SysInviteLink> getInviteLinksByOrgId(Long orgId) {
        return baseMapper.selectByOrgId(orgId);
    }

    /**
     * 根据租户ID查询邀请链接
     *
     * @param tenantId 租户ID
     * @return 邀请链接列表
     */
    public List<SysInviteLink> getInviteLinksByTenantId(Long tenantId) {
        return baseMapper.selectByTenantId(tenantId);
    }

    /**
     * 获取所有有效的邀请链接
     *
     * @return 邀请链接列表
     */
    public List<SysInviteLink> getAllValidInviteLinks() {
        return baseMapper.selectAllValid();
    }

    /**
     * 更新邀请链接信息
     *
     * @param sysInviteLink 邀请链接实体
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int updateInviteLink(SysInviteLink sysInviteLink) {
        sysInviteLink.setUpdateTime(new Date());
        return baseMapper.update(sysInviteLink);
    }

    /**
     * 根据ID删除邀请链接(逻辑删除)
     *
     * @param id 主键ID
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteInviteLinkById(Long id) {
        return baseMapper.deleteById(id);
    }

    /**
     * 批量删除邀请链接(逻辑删除)
     *
     * @param ids 主键ID列表
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchDeleteInviteLinks(List<Long> ids) {
        Map<String, Object> params = new HashMap<>();
        params.put("ids", ids);
        params.put("deleteFlag", true);
        return baseMapper.batchUpdateDeleteFlag(params);
    }

    /**
     * 批量恢复邀请链接
     *
     * @param ids 主键ID列表
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchRestoreInviteLinks(List<Long> ids) {
        Map<String, Object> params = new HashMap<>();
        params.put("ids", ids);
        params.put("deleteFlag", false);
        return baseMapper.batchUpdateDeleteFlag(params);
    }

    public String getCurrentDomain(HttpServletRequest request) {
        // 1. 获取协议（http/https）
        String scheme = request.getScheme();
        // 2. 获取服务器域名（核心）
        String serverName = request.getServerName();
        // 3. 获取端口号
        int serverPort = request.getServerPort();

        // 4. 拼接完整域名（处理默认端口，避免冗余）
        StringBuilder domain = new StringBuilder();
        domain.append(scheme).append("://").append(serverName);

        // HTTP默认端口80，HTTPS默认端口443，非默认端口需显式拼接
        if (("http".equals(scheme) && serverPort != 80)
                || ("https".equals(scheme) && serverPort != 443)) {
            domain.append(":").append(serverPort);
        }
        return domain.toString();
    }
}
    