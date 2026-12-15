package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.util.IpAddressUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.model.system.vo.req.SysLoginLogReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysLoginLogMapper;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.IpLocation;
import com.huake.erp.user.entity.SysIpHomeWhiteList;
import com.huake.erp.user.entity.SysLoginLog;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysSecurityPolicy;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.EquipmentTypeEnum;
import com.huake.erp.user.enums.LoginTypeEnum;
import com.huake.erp.user.util.UserMessagePushUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;


/**
 * 登录日志(SysLoginLog)表服务实现类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Slf4j
@Service
public class SysLoginLogService extends ServiceImpl<SysLoginLogMapper, SysLoginLog> {
    @Resource
    private SysSecurityPolicyService policyService;

    @Resource
    private SysIpHomeWhiteListService whiteListService;

    @Resource
    private SysOrganizationService organizationService;

    @Resource
    private SysUserQueryService userQueryService;

    @Resource
    private ExternalMailConfig systemMailConfig;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private SysTenantMapper tenantMapper;
    @Resource
    private MessageSource messageSource;

    /**
     * 获取当前组织登录日志分页列表
     *
     * @param pageVO 查询条件
     * @return 当前组织登录日志分页列表
     */
    public Page<SysLoginLog> selectOrgLogList(SysLoginLogReqVo pageVO) {
        pageVO.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysLoginLog> sysLoginLogPage = baseMapper.selectOrgLogList(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), pageVO);
        Locale locale = UserLocaleContextHolder.getLocale();

        // 打印Locale，确认是否是目标语言（比如en_US/zh_CN）
        log.info("当前国际化Locale：{}", locale);

        sysLoginLogPage.getRecords().forEach(sysLoginLog -> {
            String originalProvince = sysLoginLog.getProvince();
            // 打印原始值，排查是否有空格/全角等问题
            log.info("原始省份值：[{}]，长度：{}", originalProvince, originalProvince == null ? 0 : originalProvince.length());

            if (CharSequenceUtil.isNotBlank(originalProvince)) {
                String i18nName = originalProvince; // 默认值设为原始值
                String trimProvince = originalProvince.trim(); // 去除首尾空格

                try {
                    // 特殊值处理：内网、未知等（先去空格匹配）
                    if ("内网".equals(trimProvince)) {
                        i18nName = messageSource.getMessage("log.province", null, "Intranet", locale);
                        log.info("匹配内网，翻译后：{}", i18nName);
                    } else if ("未知".equals(trimProvince)) {
                        i18nName = messageSource.getMessage("log.province.unknown", null, "Unknown", locale);
                        log.info("匹配未知，翻译后：{}", i18nName);
                    } else {
                        // 普通省份名称，使用 province.{省份名称} 格式
                        String provinceKey = "province." + trimProvince;
                        i18nName = messageSource.getMessage(provinceKey, null, trimProvince, locale);
                        log.info("普通省份{}，key：{}，翻译后：{}", trimProvince, provinceKey, i18nName);
                    }

                    sysLoginLog.setIpAddress(sysLoginLog.getIpAddress().replace(sysLoginLog.getProvince(), i18nName));
                    sysLoginLog.setProvince(i18nName);

                } catch (Exception e) {
                    log.error("省份{}国际化翻译失败", originalProvince, e);
                }
            }
        });
        return sysLoginLogPage;
    }

    /**
     * 获取当前用户组织当前归属地登录日志列表
     *
     * @param loginLog 归属地
     * @param user     当前用户
     * @return 当前用户组织当前归属地登录日志列表
     */
    public List<SysLoginLog> selectUserEarlyWarningLogList(SysLoginLog loginLog, SecurityUserInfo user) {
        return baseMapper.selectUserEarlyWarningLogList(user.getOrgId(),
                user.getUserId(), loginLog.getProvince(), loginLog.getCity(), DateUtil.offsetDay(loginLog.getLoginDate(),
                        Math.negateExact(policyService.detail(user).getStatisticalPeriod())));
    }

    /**
     * 定时任务 清理过期日志：过期时间=临时白名单有效期天数+统计周期天数，超出周期清理数据
     */
    public String doClean() {
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        ////记录成功任务个数
        int totalTasks = 0;
        Integer successTasks = 0;
        // 获取所有的租户
        List<Long> tenantIds = tenantMapper.getAllTenantId();
        for (Long tenantId : tenantIds) {
            // 根据租户获取组织信息
            List<SysOrganization> organizations = organizationService.getAllOrganizationByTenantId(tenantId);
            totalTasks += organizations.size();
            for (SysOrganization organization : organizations) {
                //获取当前组织的安全策略
                SysSecurityPolicy policy = policyService.getSysSecurityPolicy(organization.getOrgId(), tenantId);
                //过期时间=临时白名单有效期天数+统计周期天数
                baseMapper.cleanByOrgId(organization.getOrgId(), DateUtil.offsetDay(DateUtil.date(),
                        -(policy.getWhitelistValidityPeriod() + policy.getStatisticalPeriod())));
                successTasks++;
            }
        }
        //返回XXL-JOB执行备注
        return CharSequenceUtil.format(xxlSuccessResponse, totalTasks, successTasks);
    }

    @Transactional(rollbackFor = Exception.class)
    public void createLoginLog(String ip,
                               SecurityUserInfo userInfo,
                               LoginTypeEnum loginTypeEnum,
                               EquipmentTypeEnum equipmentTypeEnum,
                               boolean isSwitchSource) {
        //暂时先略过租户管理员
        if (Objects.isNull(userInfo) || userInfo.getIsTenantAdmin()) {
            return;
        }
        Date loginDate = new Date();
        SysLoginLog loginLog = new SysLoginLog();
        loginLog.setId(IdWorker.getId());
        loginLog.setLoginDate(loginDate);
        loginLog.setLoginType(loginTypeEnum.getValue());
        loginLog.setRemark(equipmentTypeEnum.getDescription());
        loginLog.setUserId(userInfo.getUserId());
        loginLog.setIp(ip);
        loginLog.setTenantId(userInfo.getTenantId());
        loginLog.setOrgId(userInfo.getOrgId());
        //设定是否需要预警初始为不需要，false
        boolean isRisk = false;
        SysSecurityPolicy detail = policyService.detail(userInfo);
        try {
            //判断ip是否内网ip
            boolean internalIp = IpAddressUtils.internalIp(ip);
            //内网不预警
            if (Boolean.FALSE.equals(internalIp)) {
                //外网ip预警
                //  2023/11/7  ip解析归属地
                IpLocation location = IpAddressUtils.getRealAddressByIP(ip);
                // 本地权威库未给出省市（含来自外部兜底服务的省市）时，归属地不可信：
                // 只记录日志，不参与常用登录地比对，也不触发异地登录预警，
                // 避免外部数据源把「网段注册地」当成「实际使用地」（如 36.163.164.0/22 被判成北京市）造成误报。
                if (!location.isProvinceCityReliable()) {
                    loginLog.setProvince(CharSequenceUtil.isBlank(location.getProvince())
                            || "0".equals(location.getProvince()) ? "未知" : location.getProvince());
                    loginLog.setCity(location.getCity());
                    log.info("ip 归属地省市不可信，只记录不判定：ip={}, province={}, city={}", ip,
                            loginLog.getProvince(), loginLog.getCity());
                    return;
                }
                log.info("ip host：{}", location);
                //  2023/11/7 归属地省份、城市
                loginLog.setCity(location.getCity());
                loginLog.setProvince(location.getProvince());
                // 切换账号不进行弹窗预警
                if (LoginTypeEnum.CHECK_LOGIN.equals(loginTypeEnum) || isSwitchSource || !CharSequenceUtil.equals(location.getCountry(), "中国")) {
                    return;
                }
                //若当前组织已经设置登陆地并且判断登录归属地为常用登陆地则无需预警
                if (CharSequenceUtil.isBlank(detail.getCommonLanding()) || detail.getCommonLandingList().stream().noneMatch(c ->
                        (location.getProvince().startsWith(c.getProvince()) || c.getProvince().startsWith(location.getProvince()))
                                && (CharSequenceUtil.isBlank(location.getCity())
                                || (location.getCity().startsWith(c.getCity()) || c.getCity().startsWith(location.getCity()))))) {
                    //当前组织未设置设置登陆地，或者登录归属地不是常用登陆地则需预警
                    //归属地在白名单，则无需预警
                    boolean isExistWhiteList = whiteListService.selectIsExistWhiteList(userInfo, loginLog);
                    if (Boolean.FALSE.equals(isExistWhiteList)) {
                        //归属地不在白名单
                        //查询归属地统计周期内预警数据
                        List<SysLoginLog> sysLoginLogs = selectUserEarlyWarningLogList(loginLog, userInfo);
                        //周期内无预警则本次预警次数为第一次
                        if (CollUtil.isEmpty(sysLoginLogs)) {
                            loginLog.setWarningFrequency(1);
                        } else {
                            //周期内有预警，则预警次数为上一次加一
                            SysLoginLog recentlyLoginLog = sysLoginLogs.get(0);
                            loginLog.setWarningFrequency(recentlyLoginLog.getWarningFrequency() + 1);
                        }
                        //预警次数加上本次>=安全策略设定，则加入临时白名单，本次继续预警，下次不预警
                        if (loginLog.getWarningFrequency() >= detail.getWarningTimes()) {
                            //加入临时白名单
                            saveWhiteList(userInfo, location, loginLog);
                        }

                        isRisk = true;
                    }
                }

            } else {
                loginLog.setProvince("内网");
                loginLog.setCity("");
            }
        } catch (Exception e) {
            loginLog.setProvince("未知");
            loginLog.setCity("");
            isRisk = true;
            log.error("loginLog error, userId:{}", userInfo.getUserId(), e);
        } finally {
            //插入登录日志
            loginLog.setIsRisk(isRisk);
            super.save(loginLog);
            if (Boolean.TRUE.equals(isRisk)) {
                if (Boolean.TRUE.equals(detail.getMsgNoticeSwitch())) {
                    // 给风险登录账号p端右下角提示”您的登录IP已经发生变化!上次登录时间为 202311\01 23:14:34 登录IP为113.132.9.203(拉斯维加斯)。
                    UserMessagePushUtil.riskLoginWarningPushMessage(loginLog);
                }
                if (Boolean.TRUE.equals(detail.getMailNoticeSwitch())) {
                    riskMail(userInfo, loginLog);
                }
            }
        }
    }

    private void saveWhiteList(SecurityUserInfo userInfo, IpLocation location, SysLoginLog loginLog) {
        SysIpHomeWhiteList ipHomeWhiteList = new SysIpHomeWhiteList();
        ipHomeWhiteList.setId(IdWorker.getId());
        ipHomeWhiteList.setCity(location.getCity());
        ipHomeWhiteList.setProvince(location.getProvince());
        ipHomeWhiteList.setTenantId(userInfo.getTenantId());
        ipHomeWhiteList.setUserId(userInfo.getUserId());
        ipHomeWhiteList.setTakingEffectTime(loginLog.getLoginDate());
        ipHomeWhiteList.setOrgId(userInfo.getOrgId());
        whiteListService.getBaseMapper().insertOne(ipHomeWhiteList);
    }

    private void riskMail(SecurityUserInfo userInfo, SysLoginLog loginLog) {
        //邮件配置
        MailAccount mailAccount = new NotifyMailAccount(systemMailConfig, passwordEncoder, true, 10000L);
        String region = UserMessagePushUtil.formatRegion(loginLog.getProvince(), loginLog.getCity());
        String content = String.format("经系统检测，账号%s (%s) 在%s异地登陆成功，时间: %s,请核实是否为本人操作。",
                userInfo.getRealName(), userInfo.getAccountPhone(), region,
                DateUtil.format(loginLog.getLoginDate(), "yyyy/MM/dd HH:mm:ss"));
        // 租户管理员、总经理、风险登录账号
        //  提醒内容为"经系统检测，账号admin (134xxxx4322) 在拉斯维加斯异地登陆成功，时间: 20231101 23:14:34,请核实是否为本人操作。"
        String mail = userInfo.getAccountEmail(); //获取租户管理员
        try {
            sendLogMail(mailAccount, CollUtil.newHashSet(mail), content);
            //总经理
            SysUser orgAdmin = organizationService.getOrgGeneralManager(userInfo.getOrgId(), userInfo.getTenantId());
            if (Objects.nonNull(orgAdmin)) {
                mail = orgAdmin.getUserEmail();
                sendLogMail(mailAccount, CollUtil.newHashSet(mail), content);
            }
        } catch (Exception e) {
            log.error("riskMail error, mailAccount:{}", mail, e);
        }
    }


    /**
     * 发送风险登录邮件
     *
     * @param mailAccount
     * @param tos
     * @param content
     */
    private String sendLogMail(MailAccount mailAccount, HashSet<String> tos, String content) {
        return MailUtil.send(mailAccount, tos, "异地风险登录提示", content, Boolean.FALSE);
    }


    public IpLocation getOneByIp(String ip) {
        return baseMapper.getOneByIp(ip);
    }
}
