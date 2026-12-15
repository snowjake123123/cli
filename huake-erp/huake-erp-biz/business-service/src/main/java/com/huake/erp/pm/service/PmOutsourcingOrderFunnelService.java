package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderPageReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 漏斗筛选
 *
 * @author heyangyang
 * @since 2025-08-07
 */

@Service
public class PmOutsourcingOrderFunnelService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {

    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 制单人漏斗筛选
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<SysUser>> funnelPrepared(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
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
     * 协作人漏斗筛选
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<SysUser>> funnelCoordinator(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelCoordinator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 外协部门漏斗筛选
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<SysDept>> funnelOutsourcingDepartment(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<SysDept> data = baseMapper.funnelOutsourcingDepartment(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getDeptId(), NumberConstants.LONG_ZERO)) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 外协单位漏斗筛选
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<BpSupplierArchivesBase>> funnelOutsourcingSupplier(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<BpSupplierArchivesBase> data = baseMapper.funnelOutsourcingSupplier(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getSupplierId(), NumberConstants.LONG_ZERO)) {
                item.setSupplierName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 源单类型
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<DownListVo>> funnelSourceType(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<DownListVo> data = baseMapper.funnelSourceType(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getId(), NumberConstants.LONG_ZERO)) {
                item.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 源单制单人漏斗筛选
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<List<SysUser>> funnelSourcePrepared(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelSourcePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> funnelCreator(PmOutsourcingOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pmOutsourcingOrderService.setParam(reqVo, user);
        List<SysUser> data = baseMapper.funnelCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }
}
