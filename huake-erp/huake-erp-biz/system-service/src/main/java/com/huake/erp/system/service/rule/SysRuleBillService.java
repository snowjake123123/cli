package com.huake.erp.system.service.rule;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.SysRuleBillPageReq;
import com.huake.erp.model.system.vo.req.SysRuleBillReq;
import com.huake.erp.model.system.vo.resp.SysModuleBillVo;
import com.huake.erp.model.system.vo.resp.SysRuleBillForCode;
import com.huake.erp.model.system.vo.resp.SysRuleBillSimpleVo;
import com.huake.erp.model.system.vo.resp.SysRuleModuleMenuResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysRuleBillMapper;
import com.huake.erp.user.entity.SysUser;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 系统单据表服务实现类
 *
 * @author wangkai
 * @since 2023-03-15
 */
@Service("sysRuleBillService")
public class SysRuleBillService extends ServiceImpl<SysRuleBillMapper, SysRuleBill> {

    @Resource
    private MessageSource messageSource;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 系统单据-分页查询
     *
     * @param req 分页参数
     * @return 查询结果
     */
    public BaseResult<Page<SysRuleBill>> pageByMenu(SysRuleBillPageReq req) {
        return BaseResult.ofSuccess(
                baseMapper.listAll(req.getModuleId(),
                        new Page<>(req.getPageNum(), req.getPageSize())));
    }

    /**
     * 查询模块下所有单据
     *
     * @param moduleId 模块ID
     * @return 查询结果
     */
    public List<SysRuleBill> listFirstByMenu(Long moduleId) {
        if (Objects.isNull(moduleId)) {
            throw new ServiceException(AdminErrorCode.E16690);
        }
        return this.baseMapper.selectList(
                new LambdaQueryWrapper<SysRuleBill>()
                        .eq(SysRuleBill::getModuleId, moduleId));
    }

    /**
     * 查询模块下所有单据
     *
     * @param moduleId 模块ID
     * @return 查询结果
     */
    public List<SysRuleBillForCode> listBillForCode(Long moduleId) {
        if (Objects.isNull(moduleId)) {
            throw new ServiceException(AdminErrorCode.E16690);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysRuleBillForCode> result = this.baseMapper.listBillForCode(moduleId, user.getOrgId(),
                user.getTenantId(), user.getPvId());
        // 国际化处理
        applyBillNameI18nForCode(result);
        return result;
    }

    /**
     * 应用单据名称国际化处理（用于 SysRuleBillForCode）
     *
     * @param list 单据列表
     */
    private void applyBillNameI18nForCode(List<SysRuleBillForCode> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysRuleBillForCode bill : list) {
            if (bill != null && StringUtils.isNotBlank(bill.getBillCode()) && StringUtils.isNotBlank(bill.getBillName())) {
                String billKey = "bill." + bill.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, bill.getBillName(), locale);
                bill.setBillName(i18nBillName);
            }
        }
    }


    /**
     * 查询模块下的所有菜单
     *
     * @param moduleId 模块ID
     * @return 查询结果
     */
    public BaseResult<List<SysRuleModuleMenuResp>> listMenuForModule(Long moduleId) {
        if (Objects.isNull(moduleId)) {
            return BaseResult.ofFail(AdminErrorCode.E16690);
        }
        return BaseResult.ofSuccess(
                this.baseMapper.listMenuForModule(moduleId));
    }

    /**
     * 查询所有单据
     *
     * @return 查询结果
     */
    public BaseResult<List<SysRuleBill>> listAll() {
        List<SysRuleBill> result = this.baseMapper.selectList(
                new LambdaQueryWrapper<SysRuleBill>()
                        .isNotNull(SysRuleBill::getMenuId));
        // 国际化处理
        applyBillNameI18n(result);
        return BaseResult.ofSuccess(result);
    }

    private void applyBillNameI18n(List<SysRuleBill> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysRuleBill bill : list) {
            if (bill != null && StringUtils.isNotBlank(bill.getBillCode()) && StringUtils.isNotBlank(bill.getBillName())) {
                String billKey = "bill." + bill.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, bill.getBillName(), locale);
                bill.setBillName(i18nBillName);
            }
            if (bill != null && CollUtil.isNotEmpty(bill.getBillOperationSceneList())) {
                for (DownListVo downListVo : bill.getBillOperationSceneList()) {
                    PcsBillOperationScenarioEnum operationScenarioEnum = PcsBillOperationScenarioEnum.getByCode(downListVo.getId().intValue());
                    if (operationScenarioEnum != null) {
                        downListVo.setValue(i18nConverter.convertConstant(operationScenarioEnum.getI18nKey(), locale));
                    }
                }
            }
        }
    }


    /**
     * 查询单据详情
     *
     * @param id 单据ID
     * @return 查询结果
     */
    public BaseResult<SysRuleBill> getSysRuleBill(Long id) {
        if (Objects.isNull(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.DOCUMENT_ID_CANNOT_BE_EMPTY);
        }
        return BaseResult.ofSuccess(getById(id));
    }

    /**
     * 添加
     *
     * @param billReq 单据
     * @return 结果
     */
    public BaseResult<Integer> insert(SysRuleBillReq billReq) {
        SysRuleBill bill = BeanUtil.copyProperties(billReq, SysRuleBill.class);
        bill.setId(null);
        if (getBillMenuCount(null, bill.getMenuId()) > 0) {
            return BaseResult.ofFail(AdminErrorCode.THE_MENU_HAS_BEEN_BOUND_BY_OTHER_DOCUMENTS);
        }
        SysUser user = SecurityUtil.getUser();
        bill.setCreateBy(user.getUserId());
        bill.setCreateName(user.getRealName());
        bill.setCreateTime(new Date());
        return BaseResult.ofSuccess(baseMapper.insert(bill));
    }

    /**
     * 查询菜单绑定数量
     *
     * @param billId 单据ID
     * @param menuId 菜单ID
     * @return 数量
     */
    private int getBillMenuCount(Long billId, Long menuId) {
        if (Objects.isNull(billId)) {
            return baseMapper.selectCount(
                            new LambdaQueryWrapper<SysRuleBill>()
                                    .eq(SysRuleBill::getMenuId, menuId))
                    .intValue();
        }
        return baseMapper.selectCount(
                        new LambdaQueryWrapper<SysRuleBill>()
                                .ne(SysRuleBill::getId, billId)
                                .eq(SysRuleBill::getMenuId, menuId))
                .intValue();
    }


    /**
     * 修改
     *
     * @param billReq 单据
     * @return 结果
     */
    public BaseResult<Integer> update(SysRuleBillReq billReq) {
        if (Objects.isNull(billReq.getId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.DOCUMENT_ID_CANNOT_BE_EMPTY);
        }
        SysRuleBill bill = BeanUtil.copyProperties(billReq, SysRuleBill.class);
        if (getBillMenuCount(bill.getId(), bill.getMenuId()) > 0) {
            return BaseResult.ofFail(AdminErrorCode.THE_MENU_HAS_BEEN_BOUND_BY_OTHER_DOCUMENTS);
        }
        return BaseResult.ofSuccess(baseMapper.updateById(bill));
    }

    /**
     * 删除
     *
     * @param idList id集合
     * @return 结果
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        // 已被使用的不可删除
        // 1、编码规则
        // 2、流程
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(idList));
    }

    /**
     * 根据菜单ID查询系统单据
     *
     * @param request 请求参数
     * @return 结果
     */
    public SysRuleBill getByMenuId(HttpServletRequest request) {
        String menuId = request.getHeader(CommonConstants.MENU_KEY);
        if (StringUtils.isBlank(menuId)) {
            return null;
        }
        return getByMenuId(Long.valueOf(menuId));
    }

    /**
     * 根据菜单ID查询系统单据
     *
     * @param menuId 菜单ID
     * @return 结果
     */
    @Cacheable(cacheNames = "sys:rule:bill", unless = "#result == null")
    public SysRuleBill getByMenuId(Long menuId) {
        return baseMapper.getByMenuId(menuId);
    }

    /**
     * 根据单据代码查询系统单据
     *
     * @param billCodeEnum 单据代码枚举
     * @return 结果
     */
    public SysRuleBill getByCodeEnum(SysRuleBillCodeEnum billCodeEnum) {
        return baseMapper.selectOne(
                new LambdaQueryWrapper<SysRuleBill>()
                        .eq(SysRuleBill::getBillCode, billCodeEnum.getCode()));
    }


    /**
     * 系统模块-系统单据 树结构
     *
     * @param isApproveEnable  可否配置流程 true-是 false-否, null=不限
     * @param isCodeRuleEnable 可否配置编码规则 true-是 false-否, null=不限
     * @param isPrintEnable    可否配置打印模板 true-是 false-否, null=不限
     * @return 结果
     */
    public BaseResult<List<SysModuleBillVo>> moduleBillTree(Boolean isApproveEnable,
                                                            Boolean isCodeRuleEnable,
                                                            Boolean isPrintEnable) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysModuleBillVo> result = baseMapper.moduleBillTree(isApproveEnable, isCodeRuleEnable,
                isPrintEnable, user.getPvId(), user.getTenantId());
        // 审核流程设置中屏蔽自定义表单申请单，自定义表单流程由表单内单独维护
        result = filterApproveConfigBills(result, isApproveEnable);
        // 国际化处理
        applyI18n(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 审核流程设置中过滤无需展示的单据
     *
     * @param moduleBillList  模块单据列表
     * @param isApproveEnable 是否查询审批流程配置单据
     * @return 过滤后的模块单据列表
     */
    private List<SysModuleBillVo> filterApproveConfigBills(List<SysModuleBillVo> moduleBillList,
                                                           Boolean isApproveEnable) {
        if (!Boolean.TRUE.equals(isApproveEnable) || moduleBillList == null || moduleBillList.isEmpty()) {
            return moduleBillList;
        }
        return moduleBillList.stream()
                .map(moduleBill -> {
                    List<SysRuleBill> billList = moduleBill.getBillList();
                    if (billList == null || billList.isEmpty()) {
                        return moduleBill;
                    }
                    moduleBill.setBillList(billList.stream()
                            .filter(bill -> !SysRuleBillCodeEnum.CUSTOM_FORM_APPLY.getCode().equals(bill.getBillCode()))
                            .collect(Collectors.toList()));
                    return moduleBill;
                })
                .filter(moduleBill -> moduleBill.getBillList() != null && !moduleBill.getBillList().isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * 获取所有可打印的单据列表（仅返回id和名称）
     * 用于系统参数-系统设置中的单据下拉列表
     *
     * @return 单据列表
     */
    public List<SysRuleBillSimpleVo> listPrintEnabledBills() {
        List<SysRuleBill> bills = baseMapper.selectList(
                new LambdaQueryWrapper<SysRuleBill>()
                        .eq(SysRuleBill::getIsPrintEnable, true)
                        .select(SysRuleBill::getId, SysRuleBill::getBillName, SysRuleBill::getBillCode).orderByDesc(SysRuleBill::getId));
        // 国际化处理
        applyBillNameI18n(bills);
        // 转换为简单VO
        return bills.stream()
                .map(bill -> {
                    SysRuleBillSimpleVo vo = new SysRuleBillSimpleVo();
                    vo.setId(bill.getId());
                    vo.setBillName(bill.getBillName());
                    return vo;
                })
                .toList();
    }


    /**
     * 系统模块-系统单据 树结构
     *
     * @return 结果
     */
    public BaseResult<List<SysModuleBillVo>> systemDocuments() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysModuleBillVo> result = baseMapper.systemDocuments(user.getTenantId(), user.getPvId());
        // 国际化处理
        applyI18n(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 应用国际化处理
     *
     * @param result 模块单据列表
     */
    private void applyI18n(List<SysModuleBillVo> result) {
        if (result == null || result.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysModuleBillVo moduleBillVo : result) {
            if (moduleBillVo == null) {
                continue;
            }
            // 处理模块名称国际化
            if (StringUtils.isNotBlank(moduleBillVo.getModuleId()) && StringUtils.isNotBlank(moduleBillVo.getModuleName())) {
                String moduleKey = "module." + moduleBillVo.getModuleId();
                String i18nModuleName = messageSource.getMessage(moduleKey, null, moduleBillVo.getModuleName(), locale);
                moduleBillVo.setModuleName(i18nModuleName);
            }
            // 处理单据名称国际化
            if (moduleBillVo.getBillList() != null && !moduleBillVo.getBillList().isEmpty()) {
                for (SysRuleBill bill : moduleBillVo.getBillList()) {
                    if (bill != null && StringUtils.isNotBlank(bill.getBillCode()) && StringUtils.isNotBlank(bill.getBillName())) {
                        String billKey = "bill." + bill.getBillCode();
                        String i18nBillName = messageSource.getMessage(billKey, null, bill.getBillName(), locale);
                        bill.setBillName(i18nBillName);
                    }
                }
            }
        }
    }
}

