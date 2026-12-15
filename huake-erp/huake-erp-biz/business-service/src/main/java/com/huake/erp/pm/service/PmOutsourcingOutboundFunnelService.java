package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundPageReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 委外出库单漏斗筛选
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Service
public class PmOutsourcingOutboundFunnelService extends ServiceImpl<PmOutsourcingOutboundMapper, PmOutsourcingOutbound> {

    @Resource
    private PmOutsourcingOutboundService pmOutsourcingOutboundService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 委外出库单-制单人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return List<SysUser>
     */
    public BaseResult<List<SysUser>> funnelPrepared(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOutboundService.setParam(reqVo, user);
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
     * 委外出库单-协作人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<List<SysUser>> funnelCooperation(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOutboundService.setParam(reqVo, user);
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
     * 委外出库单-委外拣配制单人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<List<SysUser>> funnelSourcePrepared(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOutboundService.setParam(reqVo, user);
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
     * 委外出库单-销售制单人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<List<SysUser>> funnelSalePrepared(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOutboundService.setParam(reqVo, user);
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
     * 委外出库单-创建人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<List<SysUser>> funnelCreator(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOutboundService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }
}
