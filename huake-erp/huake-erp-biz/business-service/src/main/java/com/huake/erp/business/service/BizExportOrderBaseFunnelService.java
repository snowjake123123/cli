package com.huake.erp.business.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 漏斗筛选
 *
 * @author heyangyang
 * @since 2025-06-11
 */

@Service
public class BizExportOrderBaseFunnelService extends ServiceImpl<BizExportOrderBaseMapper, BizExportOrderBase> {
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 设置数据
     *
     * @param orderSelVo 查询条件
     * @param user
     */
    private static void setData(BizExportOrderSelVo orderSelVo, SecurityUserInfo user) {
        orderSelVo.setOrgId(user.getOrgId());
        orderSelVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(orderSelVo.getCreateTimeEnd())) {
            orderSelVo.setCreateTimeEnd(DateUtil.endOfDay(orderSelVo.getCreateTimeEnd()));
        }
    }

    /**
     * 出口订单分页-漏斗【部门】
     *
     * @return 部门列表
     */
    public BaseResult<Page<DeptIdName>> funnelDept(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<DeptIdName> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<DeptIdName> deptIdNamePage = baseMapper.listDept(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(deptIdNamePage.getRecords())) {
            deptIdNamePage.getRecords().forEach(deptIdName -> {
                if (Objects.equals(deptIdName.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    deptIdName.setDeptId(NullDefaultConstants.NULL_LONG);
                    deptIdName.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(deptIdNamePage);
    }

    /**
     * 出口订单分析表-漏斗【部门】
     *
     * @param orderSelVo 查询条件
     * @return 部门信息
     */
    public List<DeptIdName> saleFunnelDept(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        List<DeptIdName> deptIdNameList = baseMapper.saleFunnelDept(orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(deptIdNameList)) {
            deptIdNameList.forEach(deptIdName -> {
                if (Objects.equals(deptIdName.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    deptIdName.setDeptId(NullDefaultConstants.NULL_LONG);
                    deptIdName.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return deptIdNameList;
    }

    /**
     * 制单人信息获取
     *
     * @return 制单人信息
     */
    public BaseResult<Page<SysUser>> creators(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<SysUser> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<SysUser> data = baseMapper.creators(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String empty = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.getRecords().forEach(u -> {
            if (Objects.equals(u.getUserId(), CommonConstants.SYSTEM_BY)) {
                u.setRealName(empty);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 出口订单分析表-漏斗【制单人】
     *
     * @return 制单人信息
     */
    public BaseResult<List<SysUser>> saleFunnelCreator(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        List<SysUser> data = baseMapper.saleFunnelCreator(orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        String empty = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.forEach(u -> {
            if (Objects.equals(u.getUserId(), CommonConstants.SYSTEM_BY)) {
                u.setRealName(empty);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 创建人信息获取
     *
     * @return 创建人信息
     */
    public BaseResult<Page<SysUser>> findFounder(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<SysUser> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<SysUser> founder = baseMapper.findFounder(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        founder.getRecords().forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(founder);
    }

    /**
     * 客户分管人信息获取
     *
     * @return 客户分管人信息
     */
    public BaseResult<Page<SysUser>> customerChargeUser(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<SysUser> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<SysUser> data = baseMapper.customerChargeUser(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(u -> {
            if (Objects.equals(u.getUserId(), NullDefaultConstants.NULL_LONG)) {
                u.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 协作人信息获取
     *
     * @return 协作人信息
     */
    public BaseResult<Page<SysUser>> cooperation(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<SysUser> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<SysUser> data = baseMapper.cooperation(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(u -> {
            if (Objects.equals(u.getUserId(), NumberConstants.LONG_ZERO)) {
                u.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> follower(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<SysUser> page = new Page<>(orderSelVo.getPageNum(), orderSelVo.getPageSize());
        Page<SysUser> data = baseMapper.follower(page, orderSelVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(u -> {
            if (Objects.equals(u.getUserId(), NumberConstants.LONG_ZERO)) {
                u.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }
}
