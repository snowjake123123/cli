package com.huake.erp.job.jobhandler.edm;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.google.common.collect.Lists;
import com.huake.erp.bo.dto.BoBasicsRuleParam;
import com.huake.erp.bo.enums.BoCluePrivateSourceEnum;
import com.huake.erp.bo.enums.BoReleaseRuleEnum;
import com.huake.erp.bo.enums.BoReleaseTypeEnum;
import com.huake.erp.bo.enums.BoRuleTypeEnum;
import com.huake.erp.business.vo.BoClueRuleVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.clue.service.BoClueBaseService;
import com.huake.erp.edm.clue.service.BoClueRuleService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysOrganizationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.bo.enums.BoReleaseRuleEnum.CREATE_NO_ALLOT;
import static com.huake.erp.bo.enums.BoReleaseRuleEnum.RECEIVE_IS_INVALID;
import static com.huake.erp.bo.enums.BoReleaseRuleEnum.RECEIVE_NO_CUSTOMER;


/**
 * 线索自动释放任务
 *
 * @author lwk
 * @date 2025/03/06
 */
@Slf4j
@Component
public class BoClueAutoReleaseJob {

    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private BoClueRuleService clueRuleService;
    @Resource
    private BoClueBaseService clueBaseService;
    @Resource
    private I18nConverter i18nConverter;
    private static final List<Integer> PRIVATE_SOURCE_LIST = Lists.newArrayList(BoCluePrivateSourceEnum.ALLOT.getCode(), BoCluePrivateSourceEnum.RECEIVE.getCode());

    @XxlJob("clueAutoReleaseJob")
    public void execute() {
        XxlJobHelper.log("线索自动释放任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("线索自动释放任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        // 1.获取所有的租户
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        // 2.按照租户获取线索规则
        List<BoClueRuleVo> allOrgClueRulesByType = clueRuleService.getAllOrgClueRulesByType(BoRuleTypeEnum.AUTO_RELEASE_RULE);
        Map<String, List<BoClueRuleVo>> allOrgClueRulesMap = allOrgClueRulesByType.stream().collect(Collectors.groupingBy(r -> r.getOrgId() + "-" + r.getTenantId()));
        // 3. 按组织处理
        try {
            for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
                Long orgId = orgEntry.getKey();
                Long tenantId = orgEntry.getValue();
                if (allOrgClueRulesMap.containsKey(orgId + "-" + tenantId)) {
                    BoClueRuleVo clueRule = allOrgClueRulesMap.get(orgId + "-" + tenantId).get(0);
                    List<BoBasicsRuleParam> autoReleaseRules = clueRule.getAutoReleaseRule().stream()
                            .filter(BoBasicsRuleParam::getEnabled).collect(Collectors.toList());
                    applyReleaseRules(autoReleaseRules, orgId, tenantId);
                }
            }
            log.info("线索自动释放任务结束============================{}",
                    DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        XxlJobHelper.log("线索自动释放任务结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
    }

    private void applyReleaseRules(List<BoBasicsRuleParam> autoReleaseRules, Long orgId, Long tenantId) {
        Set<Long> releaseClueIds = new HashSet<>();
        // 遍历规则并查询出需要释放的客户
        for (BoBasicsRuleParam rule : autoReleaseRules) {
            Date queryDate = DateUtil.beginOfDay(DateUtil.offsetDay(DateUtil.parseDate(DateUtil.today()), -rule.getDays()));
            switch (BoReleaseRuleEnum.getReleaseRuleByCode(rule.getType())) {
                case CREATE_NO_ALLOT:
                    List<Long> createNoAllotClues = clueBaseService.getReleaseClueIds(CREATE_NO_ALLOT, queryDate, Lists.newArrayList(BoCluePrivateSourceEnum.CREATE.getCode()), orgId, tenantId);
                    if (CollUtil.isNotEmpty(createNoAllotClues)) {
                        releaseClueIds.addAll(createNoAllotClues);
                    }
                    break;
                case RECEIVE_NO_CUSTOMER:
                    List<Long> receiveNoCustomerClues = clueBaseService.getReleaseClueIds(RECEIVE_NO_CUSTOMER, queryDate, PRIVATE_SOURCE_LIST, orgId, tenantId);
                    if (CollUtil.isNotEmpty(receiveNoCustomerClues)) {
                        releaseClueIds.addAll(receiveNoCustomerClues);
                    }
                    break;
                case RECEIVE_NO_FOLLOW:
                    List<Long> receiveNoFollowClues = clueBaseService.selectReceiveNoFollow(orgId, tenantId, queryDate);
                    if (CollUtil.isNotEmpty(receiveNoFollowClues)) {
                        releaseClueIds.addAll(receiveNoFollowClues);
                    }
                    break;
                case RECEIVE_IS_INVALID:
                    List<Long> receiveIsInvalidClues = clueBaseService.getReleaseClueIds(RECEIVE_IS_INVALID, queryDate, PRIVATE_SOURCE_LIST, orgId, tenantId);
                    if (CollUtil.isNotEmpty(receiveIsInvalidClues)) {
                        releaseClueIds.addAll(receiveIsInvalidClues);
                    }
                    break;
                default:
                    throw new ServiceException(EdmErrorCode.E69831);
            }
        }
        if (CollUtil.isNotEmpty(releaseClueIds)) {
            SecurityUserInfo user = new SecurityUserInfo();
            user.setUserId(CommonConstants.SYSTEM_BY);
            user.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, null));
            user.setOrgId(orgId);
            user.setTenantId(tenantId);
            clueBaseService.doRelease(Lists.newArrayList(releaseClueIds), BoReleaseTypeEnum.AUTO, user);
        }
    }
}
