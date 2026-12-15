package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.vo.req.CrmOperationStatisticNewReqVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticBaseRespVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticRespVo;
import com.huake.erp.crm.vo.resp.MailFollowUpRespVo;
import com.huake.erp.mail.api.dto.ReceiveMailCountDto;
import com.huake.erp.mail.api.dto.SendMailCountDto;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.mail.api.feign.RemoteMailAccountSettingService;
import com.huake.erp.mail.api.feign.RemoteMailSendInfoService;
import com.huake.erp.mail.api.vo.ReceiveMailCountVo;
import com.huake.erp.mail.api.vo.SendMailCountVo;
import com.huake.erp.mail.api.dto.MailAccountSettingDto;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.CrmOperationStatisticsMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客户报表统计新
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Slf4j
@Service
public class CrmOperationStatisticsService extends ServiceImpl<CrmOperationStatisticsMapper, CrmOperationStatisticVo> {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    @Resource
    private RemoteMailAccountSettingService remoteMailAccountSettingService;

    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;

    @Resource
    private RemoteMailSendInfoService remoteMailSendInfoService;

    /**
     * 客户运营统计表数据查询
     * <p>
     * 员工姓名：根据范围查询所能看到的员工信息
     * 新增客户数： '员工姓名'在创建时间范围内创建的客户数量 按照创建人来统计
     * 优化客户数：统计对应员工此时间段修改客户档案的数量(后期完善 先按照操作记录以及修改记录来统计)
     * 未建潜客数: 根据当前人分管的邮箱  查询出未建档(只是针对客户、其他档案不作为参考条件)的未建档数量，按照收件箱中的发件邮箱id来确认
     * .........减去 限制建档邮箱id集合
     * .........减去 黑名单邮箱id集合
     * .........加上 有回复邮箱ID集合
     * .........没有时间范围筛选
     * .........邮箱id需要去重未潜客数
     * 未成交客户：根据创建时间、查询这段时间本人创建的未成交私海客户数之和
     * 成交客户数：根据创建时间、查询这段时间本人创建的已成交私海客户数之和
     * 私海客户数：根据创建时间查询私海未成交和已成交客户数之和
     * 公海客户数：根据创建时间、查询这段时间本人创建的公海(公海池、静默客户、黑名单)数之和
     * 领取客户数：依据时间检索查看这段时间员工领取客户的数量
     * .........算次数 同一个客户被领取了2次  记录的次数为1次
     * .........释放客户数：依据时间检索查看这段时间员工主动释放客户的数量
     * .........算次数 同一个客户被释放了2次 记录的次数为1次
     * .........按分管人算
     * 强开客户数：依据时间段检索这段时间员工被自动释放的客户数
     * .........算次数 同一个客户 分管人为张三 被强开了2次   记录数为1次
     * .........按分管人算
     * 档案完善率：按照创建时间检索出这段时间人员对应的档案完善率之和 / 档案数量
     * .......... 私海客户、公海客户、静默客户、黑名单客户  不包括回收站以及已删除的客户数据
     * 邮件跟进客户数： 按照邮件发送时间查询出这段时间的发件对应的客户数量
     * ..............归并的邮件不统计到这里
     * 电话跟进客户数： 使用联系记录创建时间，联系记录为电话跟进的客户数量，同一个客户多次电话跟进统计一次
     * 在线跟进客户数： 使用联系记录创建时间，联系记录为线上跟进的客户数量，同一个客户多次在线跟进统计一次
     * 面谈跟进客户数： 使用联系记录创建时间，联系记录为面谈跟进的客户数量，同一个客户多次面谈跟进统计一次
     * 收件数量：      依据时间检索、统计对应员工此时间段，接收邮件的总数量之和
     * 发件数量：      依据时间检索条件，统计这段时间的发送邮件之和
     * 邮件回复率：    是指收件数量/发件数量的值
     *
     * @param reqVo 查询条件
     * @return 报表信息
     */
    public BaseResult<List<CrmOperationStatisticVo>> user(CrmOperationStatisticNewReqVo reqVo) {
        // 参数设置
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.user(reqVo));
    }

    /**
     * 获取新用户信息
     *
     * @param reqVo 请求参数
     * @return 新用户信息
     */
    public BaseResult<List<CrmOperationStatisticVo>> newCustomer(CrmOperationStatisticNewReqVo reqVo) {
        // 参数设置
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.newCustomer(reqVo));
    }

    /**
     * 优化客户数据统计表
     *
     * @param reqVo 请求参数
     * @return 优化用户信息
     */
    public BaseResult<List<CrmOperationStatisticVo>> optimizeCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        reqVo.setUserIds(getUserId());
        return BaseResult.ofSuccess(baseMapper.optimizeCustomer(reqVo));
    }

    /**
     * 未建档客户数
     *
     * @param reqVo 请求参数
     * @return 未建潜客数
     */
    public BaseResult<List<CrmOperationStatisticVo>> unArchivesCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.unArchivesCustomer(reqVo));
    }

    /**
     * 未建档客户数
     *
     * @param reqVo 请求参数
     * @return 未建潜客数
     */
    public BaseResult<List<CrmOperationStatisticVo>> undocumentedCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        setMailParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.undocumentedCustomer(reqVo));
    }

    /**
     * 获取私海数量
     *
     * @param reqVo 请求参数
     * @return 私海数量
     */
    public BaseResult<List<CrmOperationStatisticVo>> privateSeaCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.privateSeaCustomer(reqVo));
    }

    /**
     * 获取公海数量
     *
     * @param reqVo 请求参数
     * @return 私海数量
     */
    public BaseResult<List<CrmOperationStatisticVo>> openSeaCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.openSeaCustomer(reqVo));
    }

    /**
     * 领取/释放/强开客户获取
     *
     * @param reqVo 请求参数
     * @return 领取/释放/强开客户获取
     */
    public BaseResult<List<CrmOperationStatisticVo>> operateCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.operateCustomer(reqVo));
    }

    /**
     * 档案完善率
     *
     * @param reqVo 请求参数
     * @return 档案完善率
     */
    public BaseResult<List<CrmOperationStatisticVo>> archivesRate(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.archivesRateCustomer(reqVo));
    }

    /**
     * 跟进客户数（邮件、电话跟进、在线跟进、面谈跟进）
     *
     * @param reqVo 请求参数
     * @return {@link BaseResult }<{@link List }<{@link CrmOperationStatisticVo }>>
     */
    public BaseResult<List<CrmOperationStatisticVo>> followCountCustomer(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        List<CrmOperationStatisticVo> result = new ArrayList<>();
        List<MailFollowUpRespVo> mailFollowCustomers = mailCountCustomer(reqVo);
        Map<Long, List<Long>> mailFollowUpMap = new HashMap<>();
        if (CollUtil.isNotEmpty(mailFollowCustomers)) {
            mailFollowUpMap = mailFollowCustomers.stream().collect(Collectors.toMap(MailFollowUpRespVo::getUserId, MailFollowUpRespVo::getCustomerIds, (k1, k2) -> k1));
        }
        List<MailFollowUpRespVo> contactRecordCustomers = contactRecordCustomer(reqVo);
        Map<Long, List<Long>> contactRecordMap = new HashMap<>();
        if (CollUtil.isNotEmpty(contactRecordCustomers)) {
            contactRecordMap = contactRecordCustomers.stream().collect(Collectors.toMap(MailFollowUpRespVo::getUserId, MailFollowUpRespVo::getCustomerIds, (k1, k2) -> k1));
        }
        List<Long> allUserIds = new ArrayList<>();
        allUserIds.addAll(mailFollowUpMap.keySet());
        allUserIds.addAll(contactRecordMap.keySet());
        for (Long userId : allUserIds) {
            Set<Long> customerIds = new HashSet<>();
            if (mailFollowUpMap.containsKey(userId)) {
                customerIds.addAll(mailFollowUpMap.get(userId));
            }
            if (contactRecordMap.containsKey(userId)) {
                customerIds.addAll(contactRecordMap.get(userId));
            }
            CrmOperationStatisticVo crmOperationStatisticVo = new CrmOperationStatisticVo();
            crmOperationStatisticVo.setUserId(userId);
            crmOperationStatisticVo.setFollowCustomNumber((long) customerIds.size());
            result.add(crmOperationStatisticVo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 邮件跟进客户数
     *
     * @param reqVo 请求参数
     * @return 邮件跟进客户数
     */
    public List<MailFollowUpRespVo> mailCountCustomer(CrmOperationStatisticNewReqVo reqVo) {
        List<MailFollowUpRespVo> result = new ArrayList<>();
        setParam(reqVo);
        // 获取邮件跟进数以及发件人
        List<MailFollowUpRespVo> mailFollowUpRespVos = baseMapper.selectMailInfo(reqVo);
        if (CollUtil.isEmpty(mailFollowUpRespVos)) {
            return result;
        }
        Map<Long, Set<Long>> mailFollowUpMap = mailFollowUpRespVos.stream().collect(
                Collectors.groupingBy(MailFollowUpRespVo::getUserId, Collectors.mapping(MailFollowUpRespVo::getCustomerId, Collectors.toSet())));
        for (Map.Entry<Long, Set<Long>> entry : mailFollowUpMap.entrySet()) {
            MailFollowUpRespVo mailFollowUpRespVo = new MailFollowUpRespVo();
            mailFollowUpRespVo.setUserId(entry.getKey());
            mailFollowUpRespVo.setCustomerIds(entry.getValue().stream().toList());
            result.add(mailFollowUpRespVo);
        }
        return result;
    }

    /**
     * 邮件跟进次数
     *
     * @param reqVo 请求参数
     * @return 邮件跟进客户数
     */
    public BaseResult<List<CrmOperationStatisticVo>> mailFollowCount(CrmOperationStatisticNewReqVo reqVo) {
        List<CrmOperationStatisticVo> statisticVos = Lists.newArrayList();
        setParam(reqVo);
        // 获取邮件跟进数以及发件人
        List<MailFollowUpRespVo> mailFollowUpRespVos = baseMapper.selectMailInfo(reqVo);
        if (CollUtil.isEmpty(mailFollowUpRespVos)) {
            return BaseResult.ofSuccess(statisticVos);
        }

        Map<Long, Set<Long>> mailFollowUpMap = mailFollowUpRespVos.stream().collect(
                Collectors.groupingBy(MailFollowUpRespVo::getUserId, Collectors.mapping(MailFollowUpRespVo::getMailId, Collectors.toSet())));
        for (Map.Entry<Long, Set<Long>> entry : mailFollowUpMap.entrySet()) {
            CrmOperationStatisticVo crmOperationStatisticVo = new CrmOperationStatisticVo();
            crmOperationStatisticVo.setUserId(entry.getKey());
            crmOperationStatisticVo.setMailCustomNumber((long) entry.getValue().size());
            statisticVos.add(crmOperationStatisticVo);
        }
        return BaseResult.ofSuccess(statisticVos);
    }


    /**
     * 邮件数量
     * <p>
     * 是指收件数量/发件数量的值
     *
     * @param reqVo 请求参数
     * @return 邮件数量
     */
    public BaseResult<List<CrmOperationStatisticVo>> mailCount(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        List<CrmOperationStatisticVo> result = new ArrayList<>();
        // 收件箱数据获取 - 使用 Feign 调用 mail 服务
        ReceiveMailCountDto receiveMailCountDto = new ReceiveMailCountDto();
        receiveMailCountDto.setOrgId(reqVo.getOrgId());
        receiveMailCountDto.setStartDate(reqVo.getStartDate());
        receiveMailCountDto.setEndDate(reqVo.getEndDate());
        receiveMailCountDto.setDataScope(reqVo.getParams() != null ? (String) reqVo.getParams().get("dataScope") : null);

        log.info("mailCount-receiveMailCountDto: {}", JSON.toJSONString(receiveMailCountDto));
        BaseResult<List<ReceiveMailCountVo>> receiveMailResult = remoteMailAccountInfoService.receiveMailCount(receiveMailCountDto);
        if (Objects.nonNull(receiveMailResult)) {
            log.info("mailCount-receiveMailResult result data : {}", JSON.toJSONString(receiveMailResult));
        }
        List<ReceiveMailCountVo> receiveMailVos = receiveMailResult.isSuccess() ? receiveMailResult.getData() : new ArrayList<>();

        // 转换为 CrmOperationStatisticVo 格式
        List<CrmOperationStatisticVo> receiveMail = receiveMailVos.stream().map(vo -> {
            CrmOperationStatisticVo statisticVo = new CrmOperationStatisticVo();
            statisticVo.setUserId(vo.getUserId());
            statisticVo.setReceiveMailNumber(vo.getReceiveMailNumber());
            return statisticVo;
        }).collect(Collectors.toList());

        Map<Long, Long> receiveMap = receiveMail.stream().collect(
                Collectors.toMap(CrmOperationStatisticVo::getUserId, CrmOperationStatisticVo::getReceiveMailNumber));

        // 发件箱数据获取 - 使用 Feign 调用 mail 服务
        SendMailCountDto sendMailCountDto = new SendMailCountDto();
        sendMailCountDto.setOrgId(reqVo.getOrgId());
        sendMailCountDto.setStartDate(reqVo.getStartDate());
        sendMailCountDto.setEndDate(reqVo.getEndDate());
        sendMailCountDto.setDataScope(reqVo.getParams() != null ? (String) reqVo.getParams().get("dataScope") : null);

        log.info("mailCount-sendMailCountDto: {}", JSON.toJSONString(sendMailCountDto));
        BaseResult<List<SendMailCountVo>> sendMailResult = remoteMailSendInfoService.sendMailCount(sendMailCountDto);
        if (Objects.nonNull(sendMailResult)) {
            log.info("mailCount-sendMailCountDto result data : {}", JSON.toJSONString(sendMailResult));
        }
        List<SendMailCountVo> sendMailVos = sendMailResult.isSuccess() ? sendMailResult.getData() : new ArrayList<>();

        // 转换为 CrmOperationStatisticVo 格式
        List<CrmOperationStatisticVo> sendMail = sendMailVos.stream().map(vo -> {
            CrmOperationStatisticVo statisticVo = new CrmOperationStatisticVo();
            statisticVo.setUserId(vo.getUserId());
            statisticVo.setSendMailNumber(vo.getSendMailNumber());
            return statisticVo;
        }).collect(Collectors.toList());

        Map<Long, Long> sendMap = sendMail.stream().collect(
                Collectors.toMap(CrmOperationStatisticVo::getUserId, CrmOperationStatisticVo::getSendMailNumber));

        // 总用户数据获取
        Set<Long> receiveUserIds = receiveMail.stream().map(CrmOperationStatisticVo::getUserId).collect(Collectors.toSet());
        Set<Long> sendUserIds = sendMail.stream().map(CrmOperationStatisticVo::getUserId).collect(Collectors.toSet());
        receiveUserIds.addAll(sendUserIds);
        for (Long receiveUserId : receiveUserIds) {
            CrmOperationStatisticVo receiveVo = new CrmOperationStatisticVo();
            receiveVo.setUserId(receiveUserId);
            receiveVo.setReceiveMailNumber(receiveMap.getOrDefault(receiveUserId, NumberConstants.LONG_ZERO));
            receiveVo.setSendMailNumber(sendMap.getOrDefault(receiveUserId, NumberConstants.LONG_ZERO));

            receiveVo.setMailResponseRate(String.valueOf(NumberConstants.LONG_ZERO));
            if (!NumberUtil.equals(receiveVo.getSendMailNumber(), NumberConstants.LONG_ZERO)) {
                // todo 百分比不处理小数位
                BigDecimal divide = new BigDecimal(receiveVo.getReceiveMailNumber())
                        .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                        .divide(new BigDecimal(receiveVo.getSendMailNumber()), NumberConstants.TWO, RoundingMode.HALF_UP);
                receiveVo.setMailResponseRate(String.valueOf(divide));
                if (divide.compareTo(NumberConstants.DECIMAL_ONE_HUNDRED) > NumberConstants.ZERO) {
                    receiveVo.setMailResponseRate(String.valueOf(NumberConstants.DECIMAL_ONE_HUNDRED));
                }
            }
            result.add(receiveVo);
        }
        log.info("mailCount-result data : {}", JSON.toJSONString(result));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 联系记录统计数据(电话跟进、在线跟进、面谈跟进)
     *
     * @param reqVo 请求参数
     * @return 联系记录统计数据
     */
    public BaseResult<List<CrmOperationStatisticVo>> contactRecordCount(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.contactRecordCustomer(reqVo));
    }

    /**
     * 联系记录统计数据
     *
     * @param reqVo 请求参数
     * @return 客户数量
     */
    public List<MailFollowUpRespVo> contactRecordCustomer(CrmOperationStatisticNewReqVo reqVo) {
        return baseMapper.allContactRecordByCustomer(reqVo);
    }

    /**
     * 客户统计
     *
     * @param reqVo 请求参数
     * @return 客户统计
     */
    public BaseResult<CustomerStatisticRespVo> customerStatistic(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        return BaseResult.ofSuccess(baseMapper.customerStatistic(reqVo));
    }

    /**
     * 客户跟进统计
     *
     * @param reqVo 请求参数
     * @return 客户跟进统计
     */
    public BaseResult<List<CustomerStatisticBaseRespVo>> customerFollowStatistic(CrmOperationStatisticNewReqVo reqVo) {
        setParam(reqVo);
        List<CustomerStatisticBaseRespVo> result = baseMapper.customerFollowStatistic(reqVo);
        // 占比计算
        if (CollUtil.isNotEmpty(result)) {
            // 计算总数
            Long total = result.stream().mapToLong(CustomerStatisticBaseRespVo::getValue).sum();

            for (CustomerStatisticBaseRespVo respVo : result) {
                respVo.setPercent(NumberUtil.div(String.valueOf(respVo.getValue()),
                        String.valueOf(total), NumberConstants.TWO, RoundingMode.HALF_UP));
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置参数信息
     *
     * @param reqVo 查询条件
     */
    private void setParam(CrmOperationStatisticNewReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置组织
        reqVo.setOrgId(user.getOrgId());
        // 当前用户
        reqVo.setUserId(user.getUserId());
        // 设置结束时间
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 设置邮箱以及黑名单信息
     *
     * @param reqVo 请求参数
     */
    private void setMailParam(CrmOperationStatisticNewReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 黑名单、限制建档邮件设置
        List<Integer> mailSettingTypeList = Lists.newArrayList(MailSettingTypeEnum.RESTRICT.getKey(),
                MailSettingTypeEnum.BLACK.getKey());
        List<MailAccountSettingDto> mailSettingByTypes =
                remoteMailAccountSettingService.getMailSettingByTypes(orgId, mailSettingTypeList).getData();
        if (CollUtil.isNotEmpty(mailSettingByTypes)) {
            List<String> restrictedMailList = mailSettingByTypes.stream().map(MailAccountSettingDto::getMailAccount)
                    .collect(Collectors.toList());
            reqVo.setRestrictedMailList(restrictedMailList);
        }
    }

    /**
     * 获取当前用户可查看的用户范围
     *
     * @return 用户id集合
     */
    private Set<Long> getUserId() {
        // 查询人员信息
        Set<Long> userIds = new HashSet<>();
        // 获取当前的用户
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!user.isOrgGeneralManager()) {
            HttpServletRequest servletRequest = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
            userIds.addAll(roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey));
            // 没有id 获取 存在0 表示全部信息
            if (CollUtil.isEmpty(userIds) || userIds.contains(NumberConstants.LONG_ZERO)) {
                userIds.clear();
            }
        }
        return userIds;
    }

}


