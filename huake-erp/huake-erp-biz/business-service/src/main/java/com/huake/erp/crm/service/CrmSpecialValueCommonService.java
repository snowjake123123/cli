package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.system.vo.resp.ContactMailRespVo;
import com.huake.erp.system.service.SysContactSpecialService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 客户设置特殊值服务类
 *
 * @author heyangyang
 * @since 2025-02-26
 */
@Service
@Slf4j
public class CrmSpecialValueCommonService {

    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysContactSpecialService sysContactSpecialService;

    /**
     * 设置客户分管热
     *
     * @param customerList       客户集合
     * @param customerIdFunc     客户id信息获取
     * @param chargeUserNameFunc 设置客户分管人信息
     * @param <T>                客户信息
     */
    public <T> void setChargeUserName(List<T> customerList, ToLongFunction<T> customerIdFunc, BiConsumer<T, String> chargeUserNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }

        Set<Long> customerIds = customerList.stream()
                .mapToLong(customerIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        // 获取分管人信息
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        if (CollUtil.isEmpty(chargeUserList)) {
            return;
        }

        Map<Long, String> chanrgeUserMap = chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                Collectors.mapping(CrmChargeUserVo::getRealName, Collectors.joining(StrPool.COMMA))));
        // 设置分管人信息
        for (T t : customerList) {
            String chargeUserName = chanrgeUserMap.getOrDefault(customerIdFunc.applyAsLong(t), StringUtils.EMPTY);
            chargeUserNameFunc.accept(t, chargeUserName);
        }
    }

    /**
     * 设置邮件联系人信息
     *
     * @param customerList       客户集合
     * @param mailIdFunc         获取mailid信息
     * @param filterPredicate    过滤的数据
     * @param chargeUserNameFunc 邮件客户联系人分管信息
     * @param <T> 客户联系人
     */
    public <T> void setMailContactName(List<T> customerList, ToLongFunction<T> mailIdFunc, ToLongFunction<T> customerIdFunc,
                                       Predicate<T> filterPredicate, BiConsumer<T, String> chargeUserNameFunc) {
        if (CollUtil.isEmpty(customerList)) {
            return;
        }

        // 获取类型为邮件的跟进记录
        Set<Long> mailIds = customerList.stream()
                .filter(filterPredicate)
                .mapToLong(mailIdFunc)
                .boxed()
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }

        List<ContactMailRespVo> contactMailList = sysContactSpecialService.selectContactBySendMailIds(mailIds);
        Map<String, String> mailContantNameMap = contactMailList.stream()
                .collect(Collectors.groupingBy(
                        ContactMailRespVo::mailCustomerGroupName,
                        Collectors.mapping(ContactMailRespVo::getContactName, Collectors.joining(StrPool.COMMA))
                ));
        customerList.stream().filter(filterPredicate).forEach(t -> {
            chargeUserNameFunc.accept(t, mailContantNameMap.getOrDefault(mailIdFunc.applyAsLong(t) + StrPool.DASHED + customerIdFunc.applyAsLong(t), StringUtils.EMPTY));
        });
    }
}
