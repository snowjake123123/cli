package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.SaleQuotationTypeEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.ServletUtils;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysPrintBillSetUp;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysPrintTemplateDefault;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.ContinuePrintEnum;
import com.huake.erp.model.system.enums.PrintFontSizeEnum;
import com.huake.erp.model.system.enums.PrintPaperEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.TemplateLanguageEnum;
import com.huake.erp.model.system.enums.TemplateTypeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysPrintBillSetUpReqVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateDeleteVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateReqVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateUpsertVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateCustomsDocumentsResp;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDetailVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplatePageRespVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysPrintTemplateMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IPrintTemplateCheckService;
import com.huake.erp.user.service.SysMenuService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 打印模板表(SysPrintTemplate)表服务实现类
 *
 * @author sunxk
 * @since 2023-07-24
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.PRINT_TEMPLATE})
public class SysPrintTemplateService extends ServiceImpl<SysPrintTemplateMapper, SysPrintTemplate> implements IFileObjService {

    @Resource
    private SysPrintTemplateMapper printTemplateMapper;
    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private IPrintTemplateCheckService printTemplateCheckService;
    @Resource
    private SysPrintTemplateDefaultService sysPrintTemplateDefaultService;
    @Resource
    private SysPrintBillSetUpService sysPrintBillSetUpService;
    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysBuildInDataRelateService buildInDataRelateService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private MessageSource messageSource;

    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    public SysPrintTemplateDetailVo queryById(Long templateId) {
        return getTemplateById(templateId);
    }

    /**
     * 分页查询打印模板
     *
     * @param pageVO 分页条件
     * @param billId 单据id
     * @return 查询结果
     */
    public BaseResult<Page<SysPrintTemplatePageRespVo>> getPage(SysPrintTemplateReqVo pageVO, Long billId) {
        Page<SysPrintTemplatePageRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<SysPrintTemplatePageRespVo> result = printTemplateMapper.getPage(pageVO, page, billId, SecurityUtil.getUser().getOrgId());
//        result.getRecords().sort((o1, o2) -> {
//            boolean onLine1 = o1.getIsDefault();
//            boolean onLine2 = o2.getIsDefault();
//            if (onLine1 ^ onLine2) {
//                return onLine1 ? -1 : 1;
//            } else {
//                return 0;
//            }
//        });
        handlerWords(result.getRecords());
        // 国际化处理
        applyBillNameI18n(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 应用单据名称国际化处理
     *
     * @param records 打印模板列表
     */
    private void applyBillNameI18n(List<SysPrintTemplatePageRespVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysPrintTemplatePageRespVo record : records) {
            if (record != null && StringUtils.isNotBlank(record.getBillCode()) && StringUtils.isNotBlank(record.getBillName())) {
                String billKey = "bill." + record.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, record.getBillName(), locale);
                record.setBillName(i18nBillName);
            }
        }
    }

    /**
     * 新增数据
     *
     * @param printTemplate 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(SysPrintTemplateUpsertVo printTemplate) {
        // 新增如果设置为默认 则把该单据下已存在的打印模板设置为非默认
        printTemplate.setOrgId(SecurityUtil.getUser().getOrgId());
        printTemplate.setTemplateId(IdWorker.getId());
        // 附件绑定
        handlerFile(printTemplate);

        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(printTemplate.getTemplateId());
        if (CollUtil.isNotEmpty(file)) {
            printTemplate.setRelatedId(file.get(0).getRelatedId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRINT_TEMPLATE, BizSourceBillTypeEnum.PRINT_TEMPLATE,
                printTemplate.getTemplateId(), printTemplate.getTemplateCode(), printTemplate.getOrgId(), printTemplate.getTenantId());
        printTemplate.setTemplateCode(sysCodeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
        printTemplateMapper.insert(printTemplate);
        // 是否默认 默认增加数据
        sysPrintTemplateDefaultService.addTemplate(printTemplate);
        return BaseResult.ofSuccess(printTemplate);
    }

    /**
     * 修改数据
     *
     * @param printTemplate 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(SysPrintTemplateUpsertVo printTemplate) {
        SysPrintTemplate template = getTemplateById(printTemplate.getTemplateId());
        if (BooleanUtil.isFalse(template.getIsSystem())) {
            printTemplate.setOrgId(SecurityUtil.getUser().getOrgId());
            BeanUtil.copyProperties(printTemplate, template);
            //修改内销订单附件信息
            handlerFile(printTemplate);
            List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(printTemplate.getTemplateId());
            if (CollUtil.isNotEmpty(file)) {
                template.setRelatedId(file.get(0).getRelatedId());
            } else {
                template.setRelatedId(null);
            }
            // 修改模板数据
            printTemplateMapper.updateById(template);

        }
        //更新内置模板启用禁用状态
        if (printTemplate.getIsSystem()) {
            //printTemplateMapper.updateMPrintTemplateStatus(printTemplate.getTemplateStatus(), printTemplate.getTemplateId());
            buildInDataRelateService.editRelatedStatus(printTemplate.getTemplateStatus(), Map.of(printTemplate.getTemplateId(), NumberConstants.ONE), DataRelateTypeEnum.PRINT_TEMPLATE);
        }

        // 默认模板处理
        sysPrintTemplateDefaultService.updateTemplate(printTemplate);
        return BaseResult.ofSuccess();
    }

    /**
     * 通过主键删除数据
     * 判斷是否存在内置打印模板 内置打印模板不允許被刪除
     *
     * @param ids 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 内置模板不能被删除
        List<SysPrintTemplatePageRespVo> result = baseMapper.selectByIds(ids, SecurityUtil.getUser().getOrgId());
        if (result.stream().anyMatch(SysPrintTemplatePageRespVo::getIsSystem)) {
            return BaseResult.ofFail(AdminErrorCode.TEMPLATE_SYSTEM_NOT_DELETE);
        }

        // 删除关联附件
        fileRelatedService.deleteFileRelatedByObjIds(ids);

        // 删除默认模板
        sysPrintTemplateDefaultService.deleteByTemplateIds(ids);

        return BaseResult.ofSuccess(baseMapper.deleteByIds(ids));
    }

    /**
     * 查询可选打印模板
     *
     * @return 查询结果
     */
    public BaseResult<List<SysPrintTemplateResp>> listTemplateForMenu(HttpServletRequest servletRequest) {
        String menuId = servletRequest.getHeader(CommonConstants.MENU_KEY);
        SysRuleBill bill = sysRuleBillService.getByMenuId(Long.valueOf(menuId));
        List<SysPrintTemplateResp> list = printTemplateMapper.listForMenu(bill.getId(), SecurityUtil.getUser().getOrgId(), null);
        // 过滤word/excel格式的数据没有连接的数据
        List<Long> relatedIdList = list.stream().filter(item -> TemplateTypeEnum.isWordOrExcelPrint(item.getTemplateType()))
                .map(SysPrintTemplateResp::getRelatedId).toList();
        if (CollUtil.isNotEmpty(relatedIdList)) {
            Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedService.getFileRelatedIdMap(relatedIdList);
            list = list.stream().filter(item -> !TemplateTypeEnum.isWordOrExcelPrint(item.getTemplateType()) || fileRelatedIdMap.containsKey(item.getRelatedId()))
                    .toList();
        }
        return BaseResult.ofSuccess(list);
    }

    public BaseResult<Object> checkAndDeleteByIds(List<SysPrintTemplateDeleteVo> deleteVoList) {
        Boolean isCanUpdate = printTemplateCheckService.checkTemplateByIds(deleteVoList);
        //判断模板有没有被禁用，如果被禁用则允许删除
        Boolean isCanDelete = deleteVoList.stream().allMatch(item ->
                NumberConstants.INTEGER_ONE.equals(this.getTemplateById(item.getTemplateId()).getTemplateStatus())
        );
        if (isCanUpdate || isCanDelete) {
            List<Long> templateIds = deleteVoList.stream().map(SysPrintTemplateDeleteVo::getTemplateId).toList();
            return this.deleteByIds(templateIds);
        }
        return BaseResult.ofFail(AdminErrorCode.THE_TEMPLATE_IS_BEING_REFERENCED);
    }

    /**
     * 根据打印设置获取打印模板信息
     *
     * @return SysPrintTemplate 打印模板信息
     */
    public SysPrintTemplate queryBySysPrintBillSetUpRespVo(HttpServletRequest request, Long orderId) {
        SysPrintBillSetUpRespVo printBillSetUpByRequest = sysPrintBillSetUpService.getPrintBillSetUpByRequest(request);
        // 模板设置有误
        if (Objects.isNull(printBillSetUpByRequest.getBillId())) {
            throw new ServiceException(AdminErrorCode.TEMPLATE_SET_UP_ERROR);
        }

        // 判断是否存在模板信息
        SysPrintTemplate template = getTemplate(printBillSetUpByRequest, orderId);
        if (Objects.nonNull(template)) {
            return template;
        }
        // 根据模板语言获取默认模板信息
        SysPrintTemplateDefault defaultTemplate =
                sysPrintTemplateDefaultService.getBySysPrintBillSetUpRespVo(printBillSetUpByRequest);
        if (Objects.nonNull(defaultTemplate)) {
            return getTemplateById(defaultTemplate.getTemplateId());
        }

        // 没有默认模板的情况下 根据语言获取内置模板信息
        List<SysPrintTemplate> templateList =
                baseMapper.queryBuiltInTemplate(printBillSetUpByRequest.getBillId(), SecurityUtil.getUser().getOrgId(), printBillSetUpByRequest.getTemplateLanguage());

        if (CollUtil.isEmpty(templateList)) {
            throw new ServiceException(AdminErrorCode.TEMPLATE_SET_UP_ERROR);
        }

        return templateList.get(NumberConstants.ZERO);
    }

    /**
     * 是否单个打印
     *
     * @param bill 单据
     * @return true 单个打印 false 批量打印
     */
    @Cacheable(cacheNames = "print:bill:single", key = "#bill.id")
    public boolean singlePrint(SysRuleBill bill) {
        // 判断单据id 是否正确
        if (Objects.isNull(bill)) {
            return false;
        }
        // 自定义表单包含字段和审批记录两个独立循环区，使用单据级填充链路
        if (Objects.equals(bill.getBillCode(), SysRuleBillCodeEnum.CUSTOM_FORM_APPLY.getCode())) {
            return true;
        }

        Long menuId = bill.getMenuId();
        SysMenu sysMenu = sysMenuService.getById(menuId);
        // 未绑定菜单的单据（差旅报销单 menu_id 为空）按 billCode 兜底，保证白名单生效
        if (Objects.isNull(sysMenu)) {
            return Objects.equals(bill.getBillCode(), SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getCode());
        }

        List<String> menuList = Arrays.asList(PermissionPrefixConstants.BIZ_SALE_ORDER_EXPORT,
                PermissionPrefixConstants.BIZ_SALE_QUOTATION_SHEET_TODO, PermissionPrefixConstants.BIZ_SALE_QUOTATION_SHEET_DONE,
                PermissionPrefixConstants.BIZ_DOMESTIC_ORDER_LIST, PermissionPrefixConstants.BIZ_PURCHASE_ORDER_LIST,
                PermissionPrefixConstants.DECLARATION_CONTRACT, PermissionPrefixConstants.DECLARATION_ORDER,
                PermissionPrefixConstants.BOXING_ORDER, PermissionPrefixConstants.COMMERCIAL_INVOICE,
                PermissionPrefixConstants.DECLARATION_DOCUMENTS, PermissionPrefixConstants.SALE_INQUIRY_ORDER,
                PermissionPrefixConstants.INVOICE_NOTIFICATION, PermissionPrefixConstants.INVOICING_APPLICATION,
                PermissionPrefixConstants.FMS_TRAVEL_EXPENSE_APPLY_LIST);
        log.info("菜单权限：{}, 过滤的菜单权限:{}", sysMenu.getPermission(), menuList);
        return menuList.contains(sysMenu.getPermission());
    }

    /**
     * 付款申请单合并是两页打印
     *
     * @param billId 单据id
     * @return true 两页打印 false 三页打印
     */
    public boolean mergePrintPageTwo(Long billId) {
        SysRuleBill bill = sysRuleBillService.getById(billId);
        if (Objects.isNull(bill)) {
            return true;
        }

        Long menuId = bill.getMenuId();
        SysMenu sysMenu = sysMenuService.getById(menuId);
        if (Objects.isNull(sysMenu)) {
            return true;
        }

        List<String> menuList = Arrays.asList(PermissionPrefixConstants.FMS_PAYMENT_APPLY_LIST);
        log.info("菜单权限：{}, 过滤的菜单权限:{}", sysMenu.getPermission(), menuList);
        return menuList.contains(sysMenu.getPermission());
    }

    /**
     * 打印模板处理
     *
     * @param printTemplate 模板数据
     */
    private void handlerFile(SysPrintTemplateUpsertVo printTemplate) {
        BizFileReq fileReq = printTemplate.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(printTemplate.getTemplateId());
            sysFileService.updateFileRelated(fileReq);
        }
    }

    /**
     * 根据模板id获取模板信息
     *
     * @param templateId 模板id
     * @return SysPrintTemplateDetailVo模板信息
     */
    private SysPrintTemplateDetailVo getTemplateById(Long templateId) {
        SysPrintTemplate printTemplate = baseMapper.queryById(templateId, SecurityUtil.getUser().getOrgId());
        if (printTemplate == null) {
            throw new ServiceException(AdminErrorCode.E16698);
        }
        SysPrintTemplateDetailVo result = new SysPrintTemplateDetailVo();
        BeanUtil.copyProperties(printTemplate, result);
        if ((TemplateTypeEnum.isWordPrint(result.getTemplateType())
                || TemplateTypeEnum.isExcelPrint(result.getTemplateType())) && !Objects.equals(result.getRelatedId(), NumberConstants.LONG_ZERO)) {
            result.setFiles(fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(templateId), FileObjTypeEnum.PRINT_TEMPLATE.getObjType()));
        }
        return result;
    }

    /**
     * word打印模板测试
     *
     * @param records 数据
     */
    private void handlerWords(List<SysPrintTemplatePageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Map<Long, Long> wordFileMap = records.stream()
                .filter(r -> TemplateTypeEnum.isWordOrExcelPrint(r.getTemplateType()))
                .filter(r -> Objects.nonNull(r.getRelatedId()) && !Objects.equals(r.getRelatedId(), NumberConstants.LONG_ZERO))
                .collect(Collectors.toMap(SysPrintTemplatePageRespVo::getTemplateId, SysPrintTemplatePageRespVo::getRelatedId));
        if (CollUtil.isEmpty(wordFileMap)) {
            return;
        }

        Set<Long> fileRelatedIds = Sets.newHashSet();
        for (Map.Entry<Long, Long> entry : wordFileMap.entrySet()) {
            fileRelatedIds.add(entry.getValue());
        }
        Map<Long, SysFileRelated> fileIdValuePathMap = fileRelatedSearchService.getFileRelatedIdMap(fileRelatedIds);

        for (SysPrintTemplatePageRespVo r : records) {
            r.setFilePath(StringUtils.EMPTY);
            SysUser user = userService.getUserInfoByUserId(r.getCreateBy());
            r.setCreateName(user == null ? "系统预制" : user.getRealName());
            if (!wordFileMap.containsKey(r.getTemplateId())) {
                continue;
            }
            SysFileRelated fileRelated = fileIdValuePathMap.get(wordFileMap.get(r.getTemplateId()));
            if (Objects.isNull(fileRelated)) {
                continue;
            }
            r.setFilePath(fileRelated.getFilePath());
            r.setFileName(fileRelated.getFileName());
        }
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<SysPrintTemplate> manages = this.list(new LambdaQueryWrapper<SysPrintTemplate>()
                .in(SysPrintTemplate::getTemplateId, ids));
        for (SysPrintTemplate info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getTemplateCode());
            model.setObjId(info.getTemplateId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取默认打印模板
     * 设置过模板优先获取设置的打印模板=》获取默认中文模板=》获取内置默认中文模板=》获取最晚内置设置的中文模板
     *
     * @param billSetUp 打印设置
     */
    public SysPrintTemplate getDefaultTemplateInfo(SysPrintBillSetUpRespVo billSetUp) {
        if (Objects.isNull(billSetUp)) {
            return null;
        }
        // 如果设置了模板 获取模板的数据
        if (Objects.nonNull(billSetUp.getTemplateId()) && !Objects.equals(billSetUp.getTemplateId(), NumberConstants.LONG_ZERO)) {
            SysPrintTemplate sysPrintTemplate = baseMapper.queryById(billSetUp.getTemplateId(), SecurityUtil.getUser().getOrgId());
            if (Objects.isNull(sysPrintTemplate) || Objects.equals(sysPrintTemplate.getTemplateStatus(), EnableDisableEnum.DISABLE.getValue())) {
                return null;
            }
            return sysPrintTemplate;
        }

        // 获取默认中文模板
        // 根据模板语言获取默认模板信息
        SysPrintTemplateDefault defaultTemplate =
                sysPrintTemplateDefaultService.getBySysPrintBillSetUpRespVo(billSetUp);
        if (Objects.nonNull(defaultTemplate)) {
            SysPrintTemplate template = baseMapper.queryById(defaultTemplate.getTemplateId(), SecurityUtil.getUser().getOrgId());
            if (Objects.nonNull(template) && Objects.equals(template.getTemplateStatus(), EnableDisableEnum.ENABLE.getValue())) {
                return template;
            }
            return null;
        }

        // 没有默认模板的情况下 根据语言获取内置模板信息
        List<SysPrintTemplate> templateList =
                baseMapper.queryBuiltInTemplate(billSetUp.getBillId(), SecurityUtil.getUser().getOrgId(), billSetUp.getTemplateLanguage());

        if (CollUtil.isEmpty(templateList)) {
            return null;
        }
        return templateList.get(NumberConstants.ZERO);
    }

    /**
     * 根据模板语言获取模板信息
     * 销售报价单需要特殊处理
     * 出口报价： 只能选择英文模板
     * 国内报价： 只能选择中文模板
     *
     * @param printBillSetUpByRequest 打印设置
     * @param orderId                 订单id
     * @return SysPrintTemplate 模板信息
     */
    private SysPrintTemplate getTemplate(SysPrintBillSetUpRespVo printBillSetUpByRequest, Long orderId) {
        SysPrintTemplate template = printBillSetUpByRequest.getTemplate();
        // 报价单语言特殊处理
        if (Objects.nonNull(orderId)) {
            Integer saleQuotationType = baseMapper.getSaleQuotationSheetById(orderId);
            if (Objects.nonNull(saleQuotationType) && saleQuotationType.equals(SaleQuotationTypeEnum.DOMESTIC.getVal())) {
                printBillSetUpByRequest.setTemplateLanguage(TemplateLanguageEnum.CHINESE.getValue());
                if (Objects.nonNull(template) && template.getTemplateLanguage().equals(TemplateLanguageEnum.ENGLISH.getValue())) {
                    template = null;
                }
            } else if (Objects.nonNull(saleQuotationType) && saleQuotationType.equals(SaleQuotationTypeEnum.EXPORT.getVal())) {
                printBillSetUpByRequest.setTemplateLanguage(TemplateLanguageEnum.ENGLISH.getValue());
                if (Objects.nonNull(template) && template.getTemplateLanguage().equals(TemplateLanguageEnum.CHINESE.getValue())) {
                    template = null;
                }
            }
        }
        return template;
    }

    /**
     * 设置单据打印设置
     *
     * @param req 请求参数
     * @return 打印设置
     */
    @Transactional(rollbackFor = Exception.class)
    public void setCustomsDocuments(SysPrintBillSetUpReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysPrintTemplatePageRespVo> list = printTemplateMapper.selectByIds(req.getTemplateIdList(), SecurityUtil.getUser().getOrgId());
        if (CollectionUtils.isEmpty(list) || list.size() != req.getTemplateIdList().size()) {
            return;
        }
        SysRuleBill bill = sysRuleBillService.getByMenuId(ServletUtils.getRequest());
        SysPrintBillSetUp sysPrintBillSetUp = new SysPrintBillSetUp();
        sysPrintBillSetUp.setUserId(SecurityUtil.getUser().getUserId());
        sysPrintBillSetUp.setBillId(bill.getId());
        //查询模版
        List<SysPrintBillSetUpRespVo> defaultTemplate =
                sysPrintBillSetUpService.getBaseMapper().getSetUpTemplateList(sysPrintBillSetUp, null);
        Map<Integer, List<SysPrintBillSetUpRespVo>> setUpMap = defaultTemplate
                .stream().collect(Collectors.groupingBy(e -> e.getTemplateDocumentType()));
        List<Long> deleteList = new ArrayList<>(defaultTemplate.size());
        List<Long> upBillSet = new ArrayList<>(defaultTemplate.size());
        List<SysPrintBillSetUp> setUpList = new ArrayList<>(list.size());
        list.forEach(x -> {
            SysPrintBillSetUp setUp = new SysPrintBillSetUp();
            if (MapUtils.isNotEmpty(setUpMap) && setUpMap.containsKey(x.getTemplateDocumentType())) {
                List<SysPrintBillSetUp> billSetUps = setUpMap.get(x.getTemplateDocumentType()).stream().filter(entry ->
                        entry.getTemplateId().equals(x.getTemplateId())).collect(Collectors.toList());
                if (CollectionUtils.isNotEmpty(billSetUps)) {
                    upBillSet.addAll(billSetUps.stream().map(obj -> obj.getSetUpId()).collect(Collectors.toList()));
                } else if (CollectionUtils.isEmpty(billSetUps)) {
                    //没有数据添加删除
                    addSysPrintBillSetUp(setUp, x, bill, user, setUpList, req);
                }
                //删除除了自己本身的数据
                deleteList.addAll(setUpMap.get(x.getTemplateDocumentType()).stream().filter(entry ->
                        !entry.getTemplateId().equals(x.getTemplateId())).map(obj -> obj.getSetUpId()).collect(Collectors.toList()));
            } else if (Objects.nonNull(x.getTemplateDocumentType())) {
                addSysPrintBillSetUp(setUp, x, bill, user, setUpList, req);
            }
        });
        if (CollectionUtils.isNotEmpty(deleteList)) {
            sysPrintBillSetUpService.removeBatchByIds(deleteList);
        }
        if (CollectionUtils.isNotEmpty(upBillSet)) {
            sysPrintBillSetUpService.getBaseMapper().updateSetUpIdsBatch(NormalDeleteEnum.NORMAL.getKey(), req.getPrintOrientation(), upBillSet);
        }
        // 新增 单据打印
        if (CollectionUtils.isNotEmpty(setUpList)) {
            sysPrintBillSetUpService.saveBatch(setUpList);
        }
        syncCustomsDocumentsPrintOrientation(bill, user, req.getPrintOrientation());
    }

    private void syncCustomsDocumentsPrintOrientation(SysRuleBill bill, SecurityUserInfo user, Integer printOrientation) {
        if (Objects.isNull(printOrientation)) {
            return;
        }
        sysPrintBillSetUpService.update(new LambdaUpdateWrapper<SysPrintBillSetUp>()
                .eq(SysPrintBillSetUp::getBillId, bill.getId())
                .eq(SysPrintBillSetUp::getUserId, user.getUserId())
                .eq(SysPrintBillSetUp::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .set(SysPrintBillSetUp::getPrintOrientation, printOrientation));
    }


    public void addSysPrintBillSetUp(SysPrintBillSetUp setUp, SysPrintTemplate sysPrintTemplate, SysRuleBill bill,
                                     SecurityUserInfo user, List<SysPrintBillSetUp> setUpList, SysPrintBillSetUpReqVo req) {
        /*setUp.setSetUpId();*/
        setUp.setBillId(bill.getId());
        setUp.setTemplateId(sysPrintTemplate.getTemplateId());
        // 设置默认语言
        setUp.setTemplateLanguage(sysPrintTemplate.getTemplateLanguage());
        setUp.setTemplateLanguage(TemplateLanguageEnum.CHINESE.getValue());
        // 默认纸张
        setUp.setPrintPaper(PrintPaperEnum.A4.getValue());
        // 默认字号
        setUp.setFontSize(PrintFontSizeEnum.NINE.getValue());
        // 默认联排打印
        setUp.setContinuePrint(ContinuePrintEnum.COLLATE.getValue());
        // 默认竖排打印
        setUp.setPrintOrientation(req.getPrintOrientation());
        setUp.setAttachmentType(NumberConstants.ZERO);
        setUp.setUserId(user.getUserId());
        setUp.setOrgId(user.getOrgId());
        setUpList.add(setUp);
    }

    /**
     * 查询可选打印模板
     *
     * @return 查询结果
     */
    public BaseResult<SysPrintTemplateCustomsDocumentsResp> getCustomsDocumentsList() {
        SysRuleBill bill = sysRuleBillService.getByMenuId(ServletUtils.getRequest());
        //SysRuleBill bill = sysRuleBillService.getByMenuId(Long.valueOf(1654035172572393473L));
        if (Objects.isNull(bill)) {
            return BaseResult.ofSuccess(new SysPrintTemplateCustomsDocumentsResp());
        }
        List<SysPrintTemplateResp> list = printTemplateMapper.listForMenu(bill.getId(), SecurityUtil.getUser().getOrgId(), null);
        Map<Integer, List<SysPrintTemplateResp>> mapSysPrintTemplate = list
                .stream().collect(Collectors.groupingBy(e -> e.getTemplateDocumentType()));
        // 过滤word/excel格式的数据没有连接的数据
        List<Long> relatedIdList = list.stream().filter(item -> TemplateTypeEnum.isWordOrExcelPrint(item.getTemplateType()))
                .map(SysPrintTemplateResp::getRelatedId).toList();
        //获取附件
        if (CollUtil.isNotEmpty(relatedIdList)) {
            Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedService.getFileRelatedIdMap(relatedIdList);
            list = list.stream().filter(item -> !TemplateTypeEnum.isWordOrExcelPrint(item.getTemplateType()) || fileRelatedIdMap.containsKey(item.getRelatedId()))
                    .toList();
        }
        //是否默认
        if (CollUtil.isNotEmpty(list)) {
            // 过滤word/excel格式的数据没有连接的数据
            List<Long> templateIdList = list.stream().filter(item -> TemplateTypeEnum.isWordOrExcelPrint(item.getTemplateType()))
                    .map(SysPrintTemplateResp::getTemplateId).toList();
            // 根据模板语言获取默认模板信息
            SysPrintBillSetUp sysPrintBillSetUp = new SysPrintBillSetUp();
            sysPrintBillSetUp.setUserId(SecurityUtil.getUser().getUserId());
            sysPrintBillSetUp.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            List<SysPrintBillSetUpRespVo> defaultTemplate =
                    sysPrintBillSetUpService.getBaseMapper().getSetUpTemplateList(sysPrintBillSetUp, templateIdList);
            Map<Integer, List<SysPrintBillSetUpRespVo>> map = defaultTemplate
                    .stream().collect(Collectors.groupingBy(e -> e.getTemplateDocumentType()));

            //设置模版
            if (MapUtils.isNotEmpty(mapSysPrintTemplate)) {
                for (Map.Entry<Integer, List<SysPrintTemplateResp>> entry : mapSysPrintTemplate.entrySet()) {
                    Integer key = entry.getKey();
                    List<SysPrintTemplateResp> valueList = entry.getValue();
                    //业务设置的
                    List<Long> businessIds =
                            valueList.stream().filter(s -> null != s.getIsDefault() && s.getIsDefault() && !s.getIsSystem()).map(obj -> obj.getTemplateId()).collect(Collectors.toList());
                    //系统内置的
                    List<Long> systemIds = valueList.stream().filter(s -> null != s.getIsDefault() && s.getIsDefault() && s.getIsSystem()).map(obj -> obj.getTemplateId()).collect(Collectors.toList());
                    for (SysPrintTemplateResp templateResp : valueList) {
                        //优先级用户自己的
                        if (MapUtils.isNotEmpty(map) && map.containsKey(key) && CollectionUtils.isNotEmpty(map.get(key)) && templateResp.getTemplateId().equals(map.get(key).get(0).getTemplateId())) {
                            templateResp.setIsDefault(Boolean.TRUE);
                            // 设置用户的打印方向
                            templateResp.setPrintOrientation(map.get(key).get(0).getPrintOrientation());
                        } else if (MapUtils.isNotEmpty(map) && map.containsKey(key)) {
                            templateResp.setIsDefault(Boolean.FALSE);
                        }
                        //业务设置的
                        if (MapUtils.isEmpty(map) && CollectionUtils.isNotEmpty(businessIds) && templateResp.getTemplateId().equals(businessIds.get(0))) {
                            templateResp.setIsDefault(Boolean.TRUE);
                        } else if (MapUtils.isEmpty(map) && CollectionUtils.isNotEmpty(businessIds)) {
                            templateResp.setIsDefault(Boolean.FALSE);
                        }
                        //系统内置的
                        if (MapUtils.isEmpty(map) && CollectionUtils.isEmpty(businessIds) &&
                                CollectionUtils.isNotEmpty(systemIds) && templateResp.getTemplateId().equals(systemIds.get(0))) {
                            templateResp.setIsDefault(Boolean.TRUE);
                        }
                    }
                    mapSysPrintTemplate.put(key, valueList);
                }
            }
        }
        SysPrintTemplateCustomsDocumentsResp result = new SysPrintTemplateCustomsDocumentsResp();
        result.setMapSysPrintTemplate(mapSysPrintTemplate);
        Integer printOrientation = getCustomsDocumentsPrintOrientation(mapSysPrintTemplate);
        result.setPrintOrientation(printOrientation);
        setCustomsDocumentsPrintOrientation(mapSysPrintTemplate, printOrientation);
        return BaseResult.ofSuccess(result);
    }

    private Integer getCustomsDocumentsPrintOrientation(Map<Integer, List<SysPrintTemplateResp>> mapSysPrintTemplate) {
        if (MapUtils.isEmpty(mapSysPrintTemplate)) {
            return null;
        }
        List<SysPrintTemplateResp> templateList = mapSysPrintTemplate.values().stream()
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(List::stream)
                .toList();
        if (templateList.stream().anyMatch(item -> NumberConstants.INTEGER_TWO.equals(item.getPrintOrientation()))) {
            return NumberConstants.INTEGER_TWO;
        }
        if (templateList.stream().anyMatch(item -> NumberConstants.INTEGER_ONE.equals(item.getPrintOrientation()))) {
            return NumberConstants.INTEGER_ONE;
        }
        return null;
    }

    private void setCustomsDocumentsPrintOrientation(Map<Integer, List<SysPrintTemplateResp>> mapSysPrintTemplate, Integer printOrientation) {
        if (MapUtils.isEmpty(mapSysPrintTemplate) || Objects.isNull(printOrientation)) {
            return;
        }
        mapSysPrintTemplate.values().stream()
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(List::stream)
                .forEach(item -> item.setPrintOrientation(printOrientation));
    }
}

