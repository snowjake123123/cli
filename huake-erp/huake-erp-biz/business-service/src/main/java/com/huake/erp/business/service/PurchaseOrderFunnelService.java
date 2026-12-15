package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.vo.req.BizPurchaseCreatorVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 采购订单漏斗服务类
 *
 * @author heyangyang
 * @since 2025-06-12
 */

@Service
public class PurchaseOrderFunnelService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> {
    @Resource
    private I18nConverter i18nConverter;

    private static void setData(BizPurchaseOrderReqVo orderReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        orderReqVo.setOrgId(user.getOrgId());
        orderReqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(orderReqVo.getEndTime())) {
            orderReqVo.setEndTime(DateUtil.endOfDay(orderReqVo.getEndTime()));
        }
    }

    public BaseResult<List<SysDept>> getDepts(BizPurchaseOrderReqVo orderReqVo) {
        setData(orderReqVo);
        List<SysDept> data = baseMapper.getDepts(orderReqVo);
        if (CollUtil.isNotEmpty(data)) {
            // 找到realName为空的元素并交换到首位
            for (int i = 0; i < data.size(); i++) {
                SysDept dept = data.get(i);
                if (ObjectUtil.equals(dept.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    dept.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
                    Collections.swap(data, 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 漏斗 制单人、创建人、客户分管人数据
     *
     * @return 漏斗数据
     */
    private static BizPurchaseCreatorVo getBizExportOrderCreatorVo() {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizPurchaseCreatorVo permissionParamVo = new BizPurchaseCreatorVo();
        permissionParamVo.setOrgId(user.getOrgId());
        permissionParamVo.setUserId(user.getUserId());
        return permissionParamVo;
    }

    /**
     * 获取所有制单人信息
     *
     * @return 制单人信息
     */
    public BaseResult<List<SysUser>> getPreparedBy(BizPurchaseOrderReqVo orderReqVo) {
        setData(orderReqVo);
        List<SysUser> data = baseMapper.getPreparedBy(orderReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 获取所有创建人信息
     *
     * @return 创建人信息
     */
    public BaseResult<List<SysUser>> getFounder(BizPurchaseOrderReqVo orderReqVo) {
        setData(orderReqVo);
        List<SysUser> data = baseMapper.getFounder(orderReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> follower(BizPurchaseOrderReqVo reqVo) {
        setData(reqVo);
        Page<SysUser> data = baseMapper.follower(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 获取协作人信息
     *
     * @return 协作人信息
     */
    public BaseResult<List<SysUser>> getCooperation(BizPurchaseOrderReqVo orderReqVo) {
        setData(orderReqVo);
        List<SysUser> data = baseMapper.getCooperation(orderReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 获取供货商分管人信息
     *
     * @return 供货商分管人信息
     */
    public BaseResult<List<SysUser>> getSupplierChargeUser(BizPurchaseOrderReqVo orderReqVo) {
        setData(orderReqVo);
        List<SysUser> supplierChargeUsers = baseMapper.getSupplierChargeUser(orderReqVo);
        if (CollUtil.isNotEmpty(supplierChargeUsers)) {
            // 找到realName为空的元素并交换到首位
            for (int i = 0; i < supplierChargeUsers.size(); i++) {
                SysUser user = supplierChargeUsers.get(i);
                if (ObjectUtil.equals(user.getUserId(), NullDefaultConstants.NULL_LONG)) {
                    user.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
                    Collections.swap(supplierChargeUsers, 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(supplierChargeUsers);
    }
}
