package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysPrintBillSetUp;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.ContinuePrintEnum;
import com.huake.erp.model.system.enums.PrintFontSizeEnum;
import com.huake.erp.model.system.enums.PrintOrientationEnum;
import com.huake.erp.model.system.enums.PrintPaperEnum;
import com.huake.erp.model.system.enums.TemplateLanguageEnum;
import com.huake.erp.model.system.vo.req.SysPrintBillSetUpReqVo;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysPrintBillSetUpMapper;
import com.huake.erp.system.service.rule.SysRuleBillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Objects;

/**
 * 单据打印设置 服务实现类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Service
@Slf4j
public class SysPrintBillSetUpService extends ServiceImpl<SysPrintBillSetUpMapper, SysPrintBillSetUp> {

    @Resource
    private SysRuleBillService sysRuleBillService;

    @Resource
    private SysPrintTemplateService sysPrintTemplateService;

    /**
     * 获取单据打印设置
     *
     * @param request 请求参数
     * @return 打印设置
     */
    public BaseResult<SysPrintBillSetUpRespVo> getPrintBillSetUp(HttpServletRequest request) {
        return BaseResult.ofSuccess(getPrintBillSetUpByRequest(request));
    }

    /**
     * 设置单据打印设置
     *
     * @param reqVo   请求参数
     * @param request 请求参数
     * @return 打印设置
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysPrintBillSetUpRespVo> setPrintBillSetUp(SysPrintBillSetUpReqVo reqVo,
                                                                 HttpServletRequest request) {
        SysRuleBill bill = sysRuleBillService.getByMenuId(request);
        SysPrintBillSetUpRespVo result = new SysPrintBillSetUpRespVo();
        if (Objects.isNull(bill)) {
            return BaseResult.ofSuccess(result);
        }

        SysPrintBillSetUp billSetUp = getByBillId(bill.getId(), null);
        if (Objects.nonNull(billSetUp)) {
            reqVo.setSetUpId(billSetUp.getSetUpId());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setBillId(bill.getId());
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setAttachmentType(Objects.isNull(reqVo.getAttachmentType()) ? NumberConstants.ZERO : reqVo.getAttachmentType());

        // 新增/修改 单据打印
        saveOrUpdate(reqVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据请求地址获取打印设置
     *
     * @param request 请求request
     * @return 打印设置
     */
    public SysPrintBillSetUpRespVo getPrintBillSetUpByRequest(HttpServletRequest request) {
        SysRuleBill bill = sysRuleBillService.getByMenuId(request);
        SysPrintBillSetUpRespVo result = getSysPrintBillSetUpRespVo(bill, null);
        // 打印设置已经存在 获取模板信息
        result.setTemplate(sysPrintTemplateService.getDefaultTemplateInfo(result));
        return result;
    }

    /**
     * 根据billId获取打印设置
     *
     * @param billId 单据id
     * @return 打印设置
     */
    public SysPrintBillSetUpRespVo getPrintBillSetUpByBillId(Long billId, Long templateId) {
        SysRuleBill bill = sysRuleBillService.getById(billId);
        return getSysPrintBillSetUpRespVo(bill, templateId);
    }

    /**
     * 根据单据id获取单据打印设置
     *
     * @param billId 单据id
     * @return 打印设置
     */
    private SysPrintBillSetUp getByBillId(Long billId, Long templateId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<SysPrintBillSetUp> queryWrapper = new LambdaQueryWrapper<SysPrintBillSetUp>()
                .eq(SysPrintBillSetUp::getBillId, billId)
                .eq(SysPrintBillSetUp::getUserId, user.getUserId())
                .eq(SysPrintBillSetUp::getOrgId, user.getOrgId())
                .eq(SysPrintBillSetUp::getDeleteFlag, NumberConstants.INTEGER_ZERO)
                //拿当前单据配置的数据如果有不为0的优先获取  实现获取当前用户的模板配置中有配置单据附件的情况，则认为此单据所有配置的模板都带附件
                .orderByDesc(SysPrintBillSetUp::getAttachmentType).last("limit 1");
        return getOne(queryWrapper);
    }

    /**
     * 获取默认值打印模板信息
     * 出口订单、报价单 默认英文打印 其他的默认中文打印
     * 纸张默认A4
     * 字号默认 9号
     * 默认联排打印
     *
     * @param billId 单据id
     * @param menuId 菜单id
     * @return 默认模板打印信息数据获取
     */
    private SysPrintBillSetUpRespVo getDefaultSetUp(Long menuId, Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysPrintBillSetUpRespVo result = new SysPrintBillSetUpRespVo();

        // 设置默认语言
        result.setTemplateLanguage(TemplateLanguageEnum.CHINESE.getValue());

        // 默认纸张
        result.setPrintPaper(PrintPaperEnum.A4.getValue());

        // 默认字号
        result.setFontSize(PrintFontSizeEnum.NINE.getValue());

        // 默认联排打印
        result.setContinuePrint(ContinuePrintEnum.COLLATE.getValue());

        // 默认竖排打印
        result.setPrintOrientation(PrintOrientationEnum.PORTRAIT.getValue());

        // 单据id
        result.setBillId(billId);

        // 默认组织id
        result.setOrgId(user.getOrgId());

        // 租户id
        result.setTenantId(user.getTenantId());
        return result;
    }

    /**
     * 获取打印模板信息
     *
     * @param bill 单据信息
     * @return 打印模板信息数据获取
     */
    private SysPrintBillSetUpRespVo getSysPrintBillSetUpRespVo(SysRuleBill bill, Long templateId) {
        SysPrintBillSetUpRespVo result = new SysPrintBillSetUpRespVo();
        if (Objects.isNull(bill)) {
            return result;
        }
        SysPrintBillSetUp billSetUp = getByBillId(bill.getId(), templateId);
        if (Objects.isNull(billSetUp)) {
            // 默认值处理
            return getDefaultSetUp(bill.getMenuId(), bill.getId());
        }
        BeanUtil.copyProperties(billSetUp, result);
        return result;
    }

}
