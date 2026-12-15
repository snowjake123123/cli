package com.huake.erp.wms.service;


import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Locale;
import java.util.Objects;


/**
 * 拣配包装单基础信息表(WmsPackingBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-28
 */

@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.PACKING_SHEET, dataCode = "packing")
public class WmsPackingFunnelService extends ServiceImpl<WmsPackingBaseMapper, WmsPackingBase> {
    @Resource
    private I18nConverter i18nConverter;

    private static void setParams(WmsPackingQueryReq queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    public BaseResult<Page<SysUser>> prepared(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> data = baseMapper.prepared(queryReq, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> creators(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> data = baseMapper.selectCreators(queryReq, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<DownListVo>> salePrepared(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<DownListVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<DownListVo> data = baseMapper.salePrepared(queryReq, page);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 源制单人列表
     *
     * @return 源制单人列表
     */
    public BaseResult<Page<SysUser>> sourceCreators(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> data = baseMapper.selectSourceCreators(queryReq, page);
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<DownListVo>> carriers(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<DownListVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<DownListVo> data = baseMapper.carriers(queryReq, page);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getId(), NumberConstants.LONG_MINUS_ONE)) {
                item.setValue(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 跟单员列表
     *
     * @param queryReq 查询参数
     * @return 跟单员列表
     */
    public BaseResult<Page<SysUser>> follower(WmsPackingQueryReq queryReq) {
        setParams(queryReq);
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<SysUser> users = baseMapper.follower(queryReq, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

}

