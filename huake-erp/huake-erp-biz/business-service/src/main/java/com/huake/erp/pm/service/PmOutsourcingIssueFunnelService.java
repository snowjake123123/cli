package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 委外发料单-基础信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Service
public class PmOutsourcingIssueFunnelService extends ServiceImpl<PmOutsourcingIssueMapper, PmOutsourcingIssue> {

    @Resource
    private PmOutsourcingIssueService pmOutsourcingIssueService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 制单人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 列表
     */
    public BaseResult<List<SysUser>> funnelPrepared(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelPrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 协作人漏斗
     *
     * @param reqVo 查询条件
     * @return 列表
     */
    public BaseResult<List<SysUser>> funnelCooperation(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelCooperation(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 源制单人漏斗
     *
     * @param reqVo 筛选条件
     * @return 列表
     */
    public BaseResult<List<SysUser>> funnelSourcePrepared(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelSourcePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(nullStr);
            } else if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 委外部门漏斗
     *
     * @param reqVo 筛选条件
     * @return 列表
     */
    public BaseResult<List<SysDept>> funnelDepartment(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysDept> data = baseMapper.funnelDepartment(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getDeptId(), NumberConstants.LONG_ZERO)) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 销售制单人漏斗
     *
     * @param reqVo 筛选条件
     * @return 列表
     */
    public BaseResult<List<SysUser>> funnelSalePrepared(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelSalePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 创建人漏斗
     *
     * @param reqVo 筛选条件
     * @return 列表
     */
    public BaseResult<List<SysUser>> funnelCreator(PmOutsourcingIssueReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingIssueService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelCreator(reqVo);
        data.forEach(i -> {
            Locale locale = UserLocaleContextHolder.getLocale();
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }
}
