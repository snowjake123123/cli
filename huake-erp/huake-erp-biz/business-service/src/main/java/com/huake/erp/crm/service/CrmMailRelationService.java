package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.api.dto.CrmMailRelationDto;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.constants.CrmConstant;
import com.huake.erp.crm.dao.CrmMailRelationMapper;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.vo.req.CrmMailPageReqVo;
import com.huake.erp.crm.vo.resp.CrmMailPageRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.model.system.vo.req.SysContactEmailVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件与客户关系Service
 *
 * @author lwk
 * @date 2025/08/07
 */
@Slf4j
@Service
public class CrmMailRelationService extends ServiceImpl<CrmMailRelationMapper, CrmMailRelation> {

    @Transactional(rollbackFor = Exception.class)
    public int saveCrmMailRelation(CrmMailRelation crmMailRelation) {
        return baseMapper.insert(crmMailRelation);
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchSaveCrmMailRelation(List<CrmMailRelation> crmMailRelations) {
        log.info("批量保存客户邮件关系 crmMailRelations：{}", crmMailRelations);
        if (CollUtil.isEmpty(crmMailRelations)) {
            return 0;
        }
        boolean existNull = crmMailRelations.stream().anyMatch(c -> StrUtil.isEmpty(c.getMail()));
        if (existNull) {
            throw new ServiceException(CustomerErrorCode.E26704);
        }
        int rows = batchSaveCrmMailRelationByTable(crmMailRelations, CrmConstant.DEFAULT_CRM_MAIL_TABLE_NAME);
        log.info("batchSaveCrmMailRelation" + crmMailRelations.size());
        return rows;
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchSaveCrmMailRelationByTable(List<CrmMailRelation> crmMailRelations, String tableName) {
        log.info("批量保存客户邮件关系 crmMailRelations：{}", crmMailRelations);
        if (CollUtil.isEmpty(crmMailRelations)) {
            return 0;
        }
        boolean existNull = crmMailRelations.stream().anyMatch(c -> StrUtil.isEmpty(c.getMail()));
        if (existNull) {
            throw new ServiceException(CustomerErrorCode.E26704);
        }
        int rows = baseMapper.batchSaveCrmMailRelation(crmMailRelations, tableName);
        log.info("batchSaveCrmMailRelation" + crmMailRelations.size());
        return rows;
    }

    @Transactional(rollbackFor = Exception.class)
    @ReflectionMethod
    public void deleteCrmMailRelation(Long customerId, List<String> mailAddressList) {
        baseMapper.deleteCrmMailRelation(customerId, mailAddressList);
    }

    /**
     * 分页获取客户所有历史邮件
     *
     * @param reqVo 查询条件
     * @return 分页的跟进记录
     */
    public Page<CrmMailPageRespVo> historyMailPage(CrmMailPageReqVo reqVo) {
        Page<CrmMailPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        String mail = reqVo.getMail();
        if (Objects.isNull(mail)) {
            return page;
        }
        return baseMapper.historyMailPage(page, reqVo);
    }

    public void handleCrmMailRelation(CrmMailRelationDto crmMailRelationDto) {
        Long orgId = crmMailRelationDto.getOrgId();
        Long tenantId = crmMailRelationDto.getTenantId();
        Set<String> emailList = crmMailRelationDto.getEmailList();
        List<MailFollowedVo> mailFollowedVos = crmMailRelationDto.getMailFollowedVos();
        log.info("执行消费findContactsByEmail开始");
        // 根据联系人的联系邮箱以及备用邮箱 查询对应的客户
        List<SysContact> contacts = findContactsByEmail(ModuleConstants.CUSTOMER, orgId, emailList);
        if (CollUtil.isEmpty(contacts)) {
            BaseResult.ofSuccess();
            return;
        }
        log.info("执行消费findContactsByEmail结束" + contacts.size());
        // 将联系人的邮箱分组
        List<Map.Entry<String, Map.Entry<SysContact, String>>> mailModulePairs = contacts.stream()
                .flatMap(contact -> {
                    List<Map.Entry<String, Map.Entry<SysContact, String>>> pairs = new ArrayList<>();
                    // 添加常用邮箱（标记类型为"common"）
                    if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                        // 存储contact和邮箱类型
                        pairs.add(new AbstractMap.SimpleEntry<>(contact.getCommonMail(), new AbstractMap.SimpleEntry<>(contact, "common")));
                    }
                    // 添加备用邮箱（标记类型为"alternative"）
                    if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                        // 存储contact和邮箱类型
                        pairs.add(new AbstractMap.SimpleEntry<>(contact.getAlternativeMail(), new AbstractMap.SimpleEntry<>(contact, "alternative")));
                    }
                    return pairs.stream();
                })
                .toList();
        log.info("执行消费mailModulePairs结束" + mailModulePairs.size());
        // 构建映射并根据邮箱类型选择排序字段
        Map<String, LinkedList<SysContact>> mailToSysContactMap = Optional.ofNullable(mailModulePairs)
                .orElseGet(Collections::emptyList)
                .stream()
                // 1. 过滤外层 entry 为 null 的元素
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        // 按邮箱地址分组（key 可能为 null，如需过滤可加 .filter(entry -> Objects.nonNull(entry.getKey()))）
                        Map.Entry::getKey,
                        Collectors.mapping(
                                Map.Entry::getValue,
                                Collectors.collectingAndThen(
                                        Collectors.toList(),
                                        list -> {
                                            // 2. 过滤内层 entry 为 null、SysContact 为 null 的元素
                                            List<Map.Entry<SysContact, String>> validList = list.stream()
                                                    .filter(Objects::nonNull) // 过滤内层 entry 为 null
                                                    .filter(innerEntry -> Objects.nonNull(innerEntry.getKey())) // 过滤 SysContact 为 null
                                                    .collect(Collectors.toList());

                                            // 排序逻辑：兼容 null 值
                                            validList.sort(
                                                    // 第一步：按邮箱类型对应的时间字段排序（处理时间为 null 的情况）
                                                    Comparator.comparing(
                                                                    (Map.Entry<SysContact, String> entry) -> {
                                                                        SysContact contact = entry.getKey();
                                                                        String type = entry.getValue();
                                                                        // 兼容 type 为 null 的情况（默认按 alternativeUpdateTime 排序）
                                                                        boolean isCommonType = "common".equals(type);
                                                                        // 获取时间字段，为 null 时返回一个极小值（确保排序不报错）
                                                                        return Optional.ofNullable(isCommonType ? contact.getCommonUpdateTime() : contact.getAlternativeUpdateTime())
                                                                                .orElse(new Date(Long.MIN_VALUE)); // 或用 nullsFirst/nullsLast
                                                                    },
                                                                    // 处理时间字段为 null 的排序规则（null 排在最前/最后，二选一）
                                                                    Comparator.nullsFirst(Comparator.naturalOrder())
                                                                    // 若想让 null 排在最后，替换为：Comparator.nullsLast(Comparator.naturalOrder())
                                                            )
                                                            // 第二步：按 contactId 排序（兼容 contactId 为 null 的情况）
                                                            .thenComparing(
                                                                    entry -> entry.getKey().getContactId(),
                                                                    Comparator.nullsFirst(Comparator.naturalOrder())
                                                            )
                                            );

                                            // 转为 LinkedList 保留排序顺序
                                            return validList.stream()
                                                    .map(Map.Entry::getKey)
                                                    .collect(Collectors.toCollection(LinkedList::new));
                                        }
                                )
                        )
                ));
        log.info("执行消费mailToSysContactMap结束" + mailToSysContactMap.size());
        buildAndSaveMailCrmRelation(orgId, tenantId, mailFollowedVos, mailToSysContactMap);
        BaseResult.ofSuccess();
    }

    private void buildAndSaveMailCrmRelation(Long orgId, Long tenantId, List<MailFollowedVo> mailFollowedVos,
                                             Map<String, LinkedList<SysContact>> mailToSysContactMap) {
        List<CrmMailRelation> mailCrmRelations = new ArrayList<>();
        for (MailFollowedVo mailFollowedVo : mailFollowedVos) {
            String mail = mailFollowedVo.getMail();
            if (!mailToSysContactMap.containsKey(mail)) {
                continue;
            }
            LinkedList<SysContact> sysContacts = mailToSysContactMap.get(mailFollowedVo.getMail());
            for (int i = 0; i < sysContacts.size(); i++) {
                SysContact sysContact = sysContacts.get(i);
                if (i != 0) {
                    Date updateTime = sysContact.getCommonUpdateTime();
                    String alternativeMail = sysContact.getAlternativeMail();
                    if (CharSequenceUtil.isNotEmpty(alternativeMail) && alternativeMail.equals(mail)) {
                        updateTime = sysContact.getAlternativeUpdateTime();
                    }
                    if (mailFollowedVo.getSendDate() == null || mailFollowedVo.getSendDate().compareTo(updateTime) < 0) {
                        continue;
                    }
                }
                CrmMailRelation mailCrmRelation = new CrmMailRelation();
                mailCrmRelation.setId(IdWorker.getId());
                mailCrmRelation.setMailId(mailFollowedVo.getMailId());
                mailCrmRelation.setMail(mailFollowedVo.getMail());
                mailCrmRelation.setType(mailFollowedVo.getType());
                mailCrmRelation.setCustomerId(sysContact.getModuleId());
                mailCrmRelation.setOrgId(orgId);
                mailCrmRelation.setTenantId(tenantId);
                mailCrmRelations.add(mailCrmRelation);
                log.info("构建并保存邮件客户关联关系，地址为：{}，邮件id:{}, 客户{}", mailCrmRelation.getMail(), mailCrmRelation.getMailId(),
                        mailCrmRelation.getCustomerId());
            }
        }
        log.info("执行消费buildAndSaveMailCrmRelation结束" + mailCrmRelations.size());
        batchSaveCrmMailRelation(mailCrmRelations);
    }

    public List<CrmMailRelation> getListByCustomerIds(List<Long> customerIds, Long orgId, Long tenantId) {
        return baseMapper.getListByCustomerIds(customerIds, orgId, tenantId);
    }

    /**
     * 查询客户已存在的「邮件id|收件邮箱」组合
     *
     * <p>同一封邮件发给客户多个联系邮箱会产生多条记录（mailId 相同、mail 不同），
     * 属于正常业务数据，因此幂等键必须包含 mail。</p>
     *
     * @param customerId 客户id
     * @param orgId      组织id
     * @param tenantId   租户id
     * @return 已关联的「邮件id|收件邮箱」组合集合
     */
    public List<String> getExistMailKeys(Long customerId, Long orgId, Long tenantId) {
        return baseMapper.selectExistMailKeysByCustomerId(customerId, orgId, tenantId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByCustomerIds(List<Long> customerIds) {
        baseMapper.deleteByCustomerIds(customerIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        baseMapper.deleteByMailIds(mailIds);
    }

    public List<SysContact> findContactsByEmail(String moduleName, Long orgId, Set<String> recipientEmailList) {
        if (CollUtil.isEmpty(recipientEmailList)) {
            return Collections.emptyList();
        }
        SysContactEmailVo sysContactEmailVo = new SysContactEmailVo();
        sysContactEmailVo.setEmailList(recipientEmailList);
        sysContactEmailVo.setModuleName(moduleName);
        sysContactEmailVo.setOrgId(orgId);
        // 此处只查询 联系人启用，并且联系人邮箱启用自动归档的
        return baseMapper.getContactByEmails(sysContactEmailVo);
    }
}
