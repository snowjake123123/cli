package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.vo.req.CrmDistributionStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmDistributionStatisticVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.report.dao.CrmDistributionStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 客户报表统计新
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Slf4j
@Service
public class CrmDistributionStatisticService extends ServiceImpl<CrmDistributionStatisticMapper, CrmDistributionStatisticVo> {

    @Resource
    private UserReportPermissionService userReportPermissionService;
    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 设置参数信息
     *
     * @param reqVo 查询条件
     */
    private void setParam(CrmDistributionStatisticReqVo reqVo, SecurityUserInfo user) {
        reqVo.setCurrentUserId(user.getUserId());
        // 设置组织
        reqVo.setOrgId(user.getOrgId());
        // 设置开始时间
        if (Objects.nonNull(reqVo.getStartDate())) {
            reqVo.setStartDate(DateUtil.beginOfDay(reqVo.getStartDate()));
        }
        // 设置结束时间
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        if (Objects.nonNull(reqVo.getCustomerType()) && reqVo.getCustomerType() == 2) {
            SysParamSetting paramSettingValue = sysParamSettingService.getParamSettingValue(SysParamKeyEnum.CRM_NEW_SHOW_SCOPE.getParamKey());
            String paramValue = paramSettingValue.getParamValue();
            if (StringUtils.isNotBlank(paramValue)) {
                int days = NumberUtil.parseInt(paramValue);
                Date date = DateUtil.offsetDay(new Date(), -days);
                reqVo.setNewCustomerDate(Objects.isNull(reqVo.getStartDate()) ?
                        date : ((DateUtil.compare(reqVo.getStartDate(), date) > 0) ? reqVo.getStartDate() : date));
            }
        }
    }

    public List<CrmDistributionStatisticVo> foreignRegion(CrmDistributionStatisticReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        setUsersByDept(reqVo);
        return baseMapper.getDistributionStatisticByRegion(reqVo);
    }

    public List<CrmDistributionStatisticVo> foreignCountry(CrmDistributionStatisticReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        setUsersByDept(reqVo);
        return baseMapper.getDistributionStatisticByCountry(reqVo);
    }

    public List<CrmDistributionStatisticVo> chinaState(CrmDistributionStatisticReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        setUsersByDept(reqVo);
        return baseMapper.getDistributionStatisticByState(reqVo);
    }

    private void setUsersByDept(CrmDistributionStatisticReqVo reqVo) {
        if (CollUtil.isNotEmpty(reqVo.getDeptIds()) && CollUtil.isEmpty(reqVo.getUserIds())) {
            UserPermissionReportVo userPermissionReportVo = new UserPermissionReportVo();
            userPermissionReportVo.setStartDate(reqVo.getStartDate());
            userPermissionReportVo.setEndDate(reqVo.getEndDate());
            userPermissionReportVo.setDeptIdList(reqVo.getDeptIds());
            BaseResult<List<SysUser>> reportUserPermission = userReportPermissionService.getReportUserPermission(userPermissionReportVo);
            if (reportUserPermission.isSuccess() && CollUtil.isNotEmpty(reportUserPermission.getData())) {
                List<Long> userIds = reportUserPermission.getData().stream().map(SysUser::getUserId).collect(Collectors.toList());
                reqVo.setUserIds(userIds);
            }
        } else if (CollUtil.isNotEmpty(reqVo.getDeptIds()) && CollUtil.isNotEmpty(reqVo.getUserIds())) {
            reqVo.setDeptIds(null);
        }
    }
}


