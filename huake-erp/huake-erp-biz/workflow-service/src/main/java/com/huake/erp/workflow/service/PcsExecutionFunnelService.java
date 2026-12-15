package com.huake.erp.workflow.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsSourceBillTypeResp;
import com.huake.erp.workflow.dao.PcsHiExecutionMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;

/**
 * 漏斗服务类
 *
 * @author heyangyang
 * @since 2025-01-08
 */
@Service
public class PcsExecutionFunnelService extends ServiceImpl<PcsHiExecutionMapper, PcsHiExecution> {
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询审批的单据类型
     *
     * @param req 查询条件
     * @return 单据类型列表
     */
    public BaseResult<List<PcsSourceBillTypeResp>> listTodo(PcsTodoListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置代办人=当前登录人
        req.setTodoId(SecurityUtil.getUser().getUserId());
        List<PcsSourceBillTypeResp> data = baseMapper.listTodoBillType(req);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsSourceBillTypeResp billType : data) {
            billType.setBillName(i18nConverter.convertConstant(billType.getBillType(), locale));
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询已办单据
     *
     * @param req 查询条件
     * @return 已办单据列表
     */
    public BaseResult<List<PcsSourceBillTypeResp>> listDone(PcsDoneListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置已办人=当前登录人
        req.setDoneId(SecurityUtil.getUser().getUserId());
        List<PcsSourceBillTypeResp> data = baseMapper.listDoneBillType(req);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsSourceBillTypeResp billType : data) {
            billType.setBillName(i18nConverter.convertConstant(billType.getBillType(), locale));
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询我的申请单据
     *
     * @param req 查询条件
     * @return 我的申请单据列表
     */
    public BaseResult<List<PcsSourceBillTypeResp>> listMyApply(PcsMyApplyListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置发起人=当前登录人
        req.setUserId(SecurityUtil.getUser().getUserId());
        List<PcsSourceBillTypeResp> data = baseMapper.listMyApplyBillType(req);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsSourceBillTypeResp billType : data) {
            billType.setBillName(i18nConverter.convertConstant(billType.getBillType(), locale));
        }
        return BaseResult.ofSuccess(data);

    }
}
