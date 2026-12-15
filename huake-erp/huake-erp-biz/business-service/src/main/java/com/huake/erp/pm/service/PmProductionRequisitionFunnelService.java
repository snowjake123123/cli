package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.vo.req.PmProductionRequisitionReqVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 生产领料单基础信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Service
public class PmProductionRequisitionFunnelService extends ServiceImpl<PmProductionRequisitionMapper, PmProductionRequisition> {

    @Resource
    private PmProductionRequisitionService pmProductionRequisitionService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 制单人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 制单人集合
     */
    public BaseResult<List<SysUser>> funnelPrepared(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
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
     * 生产员漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 生产员集合
     */
    public BaseResult<List<SysUser>> funnelSourcePrepared(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
        List<SysUser> data = baseMapper.funnelSourcePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 领料部门漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 领料部门集合
     */
    public BaseResult<List<SysDept>> funnelPickerDept(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
        List<SysDept> data = baseMapper.funnelPickerDept(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getDeptId(), NumberConstants.LONG_ZERO)) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 领料人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 领料人集合
     */
    public BaseResult<List<SysUser>> funnelPicker(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
        List<SysUser> data = baseMapper.funnelPicker(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 协作人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 协作人集合
     */
    public BaseResult<List<SysUser>> funnelCooperation(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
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
     * 创建人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 创建人集合
     */
    public BaseResult<List<SysUser>> funnelCreator(PmProductionRequisitionReqVo reqVo) {
        pmProductionRequisitionService.setParamDate(reqVo);
        return BaseResult.ofSuccess(baseMapper.funnelCreator(reqVo));
    }
}
