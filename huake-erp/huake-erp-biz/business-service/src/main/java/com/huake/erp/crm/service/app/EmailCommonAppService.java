package com.huake.erp.crm.service.app;

import com.huake.erp.system.service.CrmFollowupSettingsService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.EmailCommonAppMapper;
import com.huake.erp.mail.api.dto.EmailArchiveMailDto;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.app.EmailCrmArchivesCountReqVo;
import com.huake.erp.crm.vo.req.app.EmailCrmContactReqVo;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.req.app.EmailReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmArchivesRespVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmInfoRespVo;
import com.huake.erp.crm.vo.resp.app.EmailCrmMenuRespVo;
import com.huake.erp.crm.vo.resp.app.EmailFrequentAllContactsRespVo;
import com.huake.erp.crm.vo.resp.app.EmailFrequentContactsRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.PermissionPrefixConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.Collator;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 移动端邮件数据服务类
 *
 * @author heyangyang
 * @since 2024-01-17
 */
@Service
@Slf4j
public class EmailCommonAppService {

    @Resource
    private EmailCommonAppMapper emailCommonAppMapper;
    @Resource
    private CustomerCommonAppService customerCommonAppService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmFollowupSettingsService followupSettingsService;
    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;

    /**
     * 获取常用联系人
     *
     * @param reqVo 请求参数
     * @return
     */
    public BaseResult<List<EmailFrequentContactsRespVo>> getFrequentContacts(EmailFrequentContactsReqVo reqVo) {
        // 公海池客户特殊处理
        reqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
        return BaseResult.ofSuccess(emailCommonAppMapper.getFrequentContacts(reqVo));
    }

    /**
     * 获取邮件
     *
     * @param reqVo 查询条件
     * @return
     */
    public BaseResult<List<String>> getMail(EmailReqVo reqVo) {
        List<String> result = Lists.newArrayList();
        
        // 分别处理档案邮件和账号邮件
        List<String> archiveResult = Lists.newArrayList();
        List<String> accountResult = Lists.newArrayList();
        
        // 处理档案相关的邮件
        if (CollUtil.isNotEmpty(reqVo.getArchiveIdList())) {
            EmailReqVo archiveReqVo = new EmailReqVo();
            archiveReqVo.setArchiveIdList(reqVo.getArchiveIdList());
            archiveReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            archiveResult = emailCommonAppMapper.getMail(archiveReqVo);
        }
        
        // 处理账号相关的邮件 - 通过Feign调用mail服务
        if (CollUtil.isNotEmpty(reqVo.getAccountIdList())) {
            EmailArchiveMailDto mailDto = new EmailArchiveMailDto();
            mailDto.setAccountIdList(reqVo.getAccountIdList());
            mailDto.setOrgId(SecurityUtil.getUser().getOrgId());
            BaseResult<List<String>> mailResult = remoteMailAccountInfoService.getAccountMailList(mailDto);
            if (mailResult.isSuccess() && CollUtil.isNotEmpty(mailResult.getData())) {
                accountResult = mailResult.getData();
            }
        }
        
        // 合并结果
        result.addAll(archiveResult);
        result.addAll(accountResult);
        result = result.stream().filter(StringUtils::isNotBlank).distinct().toList();
        
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取所有用户
     *
     * @return
     */
    public BaseResult<Map<String, List<EmailFrequentAllContactsRespVo>>> getAllUser(EmailFrequentContactsReqVo reqVo) {
        reqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
        List<EmailFrequentContactsRespVo> allUser = emailCommonAppMapper.getAllUser(reqVo);
        return BaseResult.ofSuccess(transData(allUser));
    }

    /**
     * 获取所有用户分页
     *
     * @return
     */
    public BaseResult<Page<EmailFrequentContactsRespVo>> getAllUserPage(EmailFrequentContactsReqVo reqVo) {
        // 公海客户特殊处理
        reqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(emailCommonAppMapper.getAllUserPage(page, reqVo));
    }

    /**
     * 数据转换 (需要分组转换数据)
     *
     * @param allUser 所有用户
     * @return
     */
    private Map<String, List<EmailFrequentAllContactsRespVo>> transData(List<EmailFrequentContactsRespVo> allUser) {
        List<EmailFrequentAllContactsRespVo> allRespVoList = BeanUtil.copyToList(allUser, EmailFrequentAllContactsRespVo.class);
        String regex = "[a-zA-Z]";
        for (EmailFrequentAllContactsRespVo emailFrequentContactsRespVo : allRespVoList) {
            String enName = StringUtils.EMPTY;
            String initial = StringUtils.EMPTY;
            // 名称为空时，设置为空字符串
            if (Objects.isNull(emailFrequentContactsRespVo.getName())) {
                emailFrequentContactsRespVo.setName(StringUtils.EMPTY);
            }

            // 获取英文名称
            if (StringUtils.isNotBlank(emailFrequentContactsRespVo.getName())) {
                enName = PinyinUtil.getPinyin(emailFrequentContactsRespVo.getName());
                initial = enName.substring(NumberConstants.ZERO, NumberConstants.ONE).toUpperCase();
            }

            // 特殊字符放到#号中  非 a-z 或 A-Z
            if (!initial.matches(regex)) {
                initial = StringPool.HASH;
            }

            emailFrequentContactsRespVo.setEnName(enName);
            emailFrequentContactsRespVo.setInitial(initial);
        }

        // 排序
        allRespVoList.sort((o1, o2) -> Collator.getInstance(Locale.CHINA).compare(o1.getEnName(), o2.getEnName()));

        // 分组
        return allRespVoList.stream().collect(Collectors.groupingBy(EmailFrequentAllContactsRespVo::getInitial,
                LinkedHashMap::new, Collectors.toList()));
    }

    public BaseResult<List<EmailCrmArchivesRespVo>> listCrmArchives() {
        // 获取用户数量
        SecurityUserInfo user = SecurityUtil.getUser();
        List<EmailCrmArchivesRespVo> respVos = new LinkedList<>();
        List<CurrUserMenuRespVo> menuList = user.getMenuList();
        List<Long> deptIds = customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds();
        EmailCrmArchivesCountReqVo emailCrmArchivesCountReqVo = new EmailCrmArchivesCountReqVo();
        emailCrmArchivesCountReqVo.setDeptIds(deptIds);
        emailCrmArchivesCountReqVo.setOrgId(user.getOrgId());
        emailCrmArchivesCountReqVo.setNewCustomerDate(setNewCustomerShowScope());
        followupSettingsService.prepare(emailCrmArchivesCountReqVo, user.getOrgId(), user.getTenantId());
        List<EmailCrmMenuRespVo> userCount = emailCommonAppMapper
                .getCrmArchivesCount(emailCrmArchivesCountReqVo);
        // 私海客户
        buildCrmPrivateData(menuList, userCount, respVos);
        // 公海客户
        buildCrmOpenPoolData(menuList, userCount, respVos);

        return BaseResult.ofSuccess(respVos);
    }

    private static void buildCrmOpenPoolData(List<CurrUserMenuRespVo> menuList,
                                             List<EmailCrmMenuRespVo> userCount,
                                             List<EmailCrmArchivesRespVo> respVos) {
        // 公海（公海池）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_OPEN_POOL_LIST,
                respVos, menuList, userCount, NumberConstants.INTEGER_FIVE, NumberConstants.INTEGER_ONE);
        // 公海（客户池）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_CUSTOMER_POOL_LIST,
                respVos, menuList, userCount, NumberConstants.INTEGER_SIX, NumberConstants.INTEGER_ONE);
        // 公海（黑名单）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_BLACKLIST_LIST,
                respVos, menuList, userCount, NumberConstants.INTEGER_SEVEN, NumberConstants.INTEGER_ONE);
    }

    private static void buildCrmPrivateData(List<CurrUserMenuRespVo> menuList,
                                            List<EmailCrmMenuRespVo> userCount,
                                            List<EmailCrmArchivesRespVo> respVos) {
        // 私海（全部）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_PRIVATE_ALL,
                respVos, menuList, userCount, NumberConstants.INTEGER_ZERO, NumberConstants.INTEGER_ZERO);
        // 私海（客户商机）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_PRIVATE_FOLLOW,
                respVos, menuList, userCount, NumberConstants.INTEGER_ONE, NumberConstants.INTEGER_ZERO);
        // 私海（新增）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_PRIVATE_UNSETTLED,
                respVos, menuList, userCount, NumberConstants.INTEGER_TWO, NumberConstants.INTEGER_ZERO);
        // 私海（重点）
        buildCrmArchivesResp(PermissionPrefixConstants.CRM_PRIVATE_IMPORTANCE,
                respVos, menuList, userCount, NumberConstants.INTEGER_FOUR, NumberConstants.INTEGER_ZERO);
    }

    public static void buildCrmArchivesResp(String permission,
                                            List<EmailCrmArchivesRespVo> respVos,
                                            List<CurrUserMenuRespVo> menuList,
                                            List<EmailCrmMenuRespVo> userCount,
                                            Integer menuType, Integer rootMenuType) {
        Optional<CurrUserMenuRespVo> privateData = menuList.stream()
                .filter(i -> StringUtils.equals(i.getPermission(), permission)).findFirst();
        if (privateData.isPresent()) {
            CurrUserMenuRespVo menu = privateData.get();
            EmailCrmArchivesRespVo crmArchivesRespVo = new EmailCrmArchivesRespVo();
            crmArchivesRespVo.setMenuId(menu.getMenuId());
            crmArchivesRespVo.setMenuName(menu.getMenuName());
            crmArchivesRespVo.setMenuType(menuType);
            crmArchivesRespVo.setRootMenuType(rootMenuType);
            Optional<Long> number = userCount.stream()
                    .filter(i -> menuType.equals(i.getType()))
                    .map(EmailCrmMenuRespVo::getNumber).findFirst();
            number.ifPresent(crmArchivesRespVo::setNumber);
            respVos.add(crmArchivesRespVo);
        }
    }

    public BaseResult<Page<EmailCrmInfoRespVo>> listCrmContact(EmailCrmContactReqVo reqVo) {
        Page<EmailCrmInfoRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (NumberConstants.INTEGER_FIVE.equals(reqVo.getType())) {
            // 公海池客户特殊处理
            reqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
            reqVo.setCustomerStatus(CustomerStatusEnum.PUBLIC.getValue());
            Page<EmailCrmInfoRespVo> iPage = emailCommonAppMapper.listCrmPublicPool(page, reqVo);
            return BaseResult.ofSuccess(iPage);
        }
        // 私海客户
        privateOffshore(reqVo);
        // 公海客户
        highSeas(reqVo);
        if (reqVo.getIsFollowedUp() != null) {
            SecurityUserInfo user = SecurityUtil.getUser();
            followupSettingsService.prepare(reqVo, user.getOrgId(), user.getTenantId());
        }
        Page<EmailCrmInfoRespVo> iPage = emailCommonAppMapper.listCustomer(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    private void highSeas(EmailCrmContactReqVo reqVo) {
        if (NumberConstants.INTEGER_SIX.equals(reqVo.getType())) {
            reqVo.setCustomerStatus(CustomerStatusEnum.CUSTOMER_POOL.getValue());
        }
        if (NumberConstants.INTEGER_SEVEN.equals(reqVo.getType())) {
            reqVo.setCustomerStatus(CustomerStatusEnum.BLACK_LIST.getValue());
        }
    }

    private void privateOffshore(EmailCrmContactReqVo reqVo) {
        reqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getType())) {
            reqVo.setIsFollowedUp(Boolean.TRUE);
        }
        if (NumberConstants.INTEGER_TWO.equals(reqVo.getType())) {
            // 根据参数设置新增客户数据展示范围
            reqVo.setNewCustomerDate(setNewCustomerShowScope());
            reqVo.setCustomerIdentity(NumberConstants.INTEGER_ZERO);
        }
        if (NumberConstants.INTEGER_FOUR.equals(reqVo.getType())) {
            reqVo.setTraceStatus(NumberConstants.INTEGER_THREE);
        }
    }

    public BaseResult<Set<EmailCrmInfoRespVo>> allCrmContact(EmailCrmContactReqVo reqVo) {
        EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
        tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        tmpReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        if (CollUtil.isNotEmpty(reqVo.getTypes())) {
            // 私海全部客户
            if (reqVo.getTypes().contains(NumberConstants.INTEGER_ZERO)) {
                return getListBaseResult(reqVo);
            }
            if (reqVo.getTypes().contains(Integer.valueOf(CustomerDealStatusEnum.UNSETTLED.getDealStatus()))
                    && reqVo.getTypes().contains(Integer.valueOf(CustomerDealStatusEnum.CLOSED.getDealStatus()))) {
                return getListBaseResult(reqVo);
            }
            // 公海全部
            if (reqVo.getTypes().contains(NumberConstants.INTEGER_EIGHT)) {
                tmpReqVo.setCustomerStatus(null);
                tmpReqVo.setCustomerStatusList(Arrays.asList(1, 2, 3));
                return getListBaseResult(reqVo);
            }
            Set<EmailCrmInfoRespVo> respVos = new HashSet<>();
            // 私海客户
            if (batchPrivateOffshore(reqVo, respVos)) {
                return BaseResult.ofSuccess(respVos.stream().limit(100).collect(Collectors.toSet()));
            }
            // 公海客户
            if (batchHighSeas(reqVo, respVos)) {
                return BaseResult.ofSuccess(respVos.stream().limit(100).collect(Collectors.toSet()));
            }
            return BaseResult.ofSuccess(respVos);
        }
        return BaseResult.ofSuccess(new HashSet<>());
    }

    private boolean batchHighSeas(EmailCrmContactReqVo reqVo, Set<EmailCrmInfoRespVo> respVos) {
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_FIVE)) {
            // 公海池客户特殊处理
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.PUBLIC.getValue());
            List<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCrmPublicPool(tmpReqVo);
            respVos.addAll(resultList);
            if (respVos.size() >= 100) {
                return true;
            }
        }
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_SIX)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.CUSTOMER_POOL.getValue());
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            if (respVos.size() >= 100) {
                return true;
            }
        }
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_SEVEN)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.BLACK_LIST.getValue());
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            return respVos.size() >= 100;
        }
        return false;
    }

    private boolean batchPrivateOffshore(EmailCrmContactReqVo reqVo, Set<EmailCrmInfoRespVo> respVos) {
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_ONE)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            SecurityUserInfo user = SecurityUtil.getUser();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setKeyword(reqVo.getKeyword());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
            tmpReqVo.setOrgId(user.getOrgId());
            tmpReqVo.setIsFollowedUp(Boolean.TRUE);
            followupSettingsService.prepare(tmpReqVo, user.getOrgId(), user.getTenantId());
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            if (respVos.size() >= 100) {
                return true;
            }
        }
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_TWO)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
            tmpReqVo.setDealStatus(Integer.valueOf(CustomerDealStatusEnum.UNSETTLED.getDealStatus()));
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            if (respVos.size() >= 100) {
                return true;
            }
        }
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_THREE)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
            tmpReqVo.setDealStatus(Integer.valueOf(CustomerDealStatusEnum.CLOSED.getDealStatus()));
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            if (respVos.size() >= 100) {
                return true;
            }
        }
        if (reqVo.getTypes().contains(NumberConstants.INTEGER_FOUR)) {
            EmailCrmContactReqVo tmpReqVo = new EmailCrmContactReqVo();
            tmpReqVo.setParams(reqVo.getParams());
            tmpReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            tmpReqVo.setTraceStatus(NumberConstants.INTEGER_THREE);
            tmpReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
            Set<EmailCrmInfoRespVo> resultList = emailCommonAppMapper.listCustomer(tmpReqVo);
            respVos.addAll(resultList);
            return respVos.size() >= 100;
        }
        return false;
    }

    private BaseResult<Set<EmailCrmInfoRespVo>> getListBaseResult(EmailCrmContactReqVo reqVo) {
        if (reqVo.getIsFollowedUp() != null) {
            SecurityUserInfo user = SecurityUtil.getUser();
            followupSettingsService.prepare(reqVo, user.getOrgId(), user.getTenantId());
        }
        Set<EmailCrmInfoRespVo> respVos = emailCommonAppMapper.listCustomer(reqVo);
        if (respVos.size() >= 100) {
            respVos = respVos.stream().limit(100).collect(Collectors.toSet());
        }
        return BaseResult.ofSuccess(respVos);
    }

    private Date setNewCustomerShowScope() {
        SysParamSetting paramSettingValue = sysParamSettingService.getParamSettingValue(SysParamKeyEnum.CRM_NEW_SHOW_SCOPE.getParamKey());
        String paramValue = paramSettingValue.getParamValue();
        if (StringUtils.isNotBlank(paramValue)) {
            int days = NumberUtil.parseInt(paramValue);
            return DateUtil.offsetDay(DateUtil.beginOfDay(new Date()), -days);
        }
        return null;
    }
}
