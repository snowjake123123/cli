package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.net.Ipv4Util;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.IpParseUtil;
import com.huake.erp.mail.dao.MailSendTraceMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailSendTrace;
import com.huake.erp.user.entity.IpLocation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Objects;

/**
 * 发件箱邮件已读追踪
 *
 * @author xiaokang
 * @since 2024-04-08
 */
@Slf4j
@Service
public class MailSendTraceService extends ServiceImpl<MailSendTraceMapper, MailSendTrace> {


    @Resource
    private MailInfoService mailInfoService;

    @Value("${mail.trace.url}")
    private String mailTraceUrl;

    /**
     * 保存邮件追踪记录
     *
     * @param mailId 邮件的唯一标识符
     */
    public void traceRecord(Long mailId, HttpServletRequest request) {
        MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
        if (Objects.isNull(mailInfo)) {
            log.error("trace mail doesn't exist mailId = {}", mailId);
            return;
        }
        MailSendTrace sendTrace = baseMapper.getTraceRecordByMailId(mailId);
        if (Objects.isNull(sendTrace)) {
            sendTrace = new MailSendTrace();
            sendTrace.setReadCount(1);
            sendTrace.setTraceMailId(mailId);
        } else {
            sendTrace.setReadCount(sendTrace.getReadCount() + 1);
        }
        sendTrace.setLastReadTime(new Date());
        String clientIp = ServletUtil.getClientIP(request);
        sendTrace.setLastIpAddress(clientIp);
        if (CharSequenceUtil.isNotBlank(clientIp) && !Ipv4Util.isInnerIP(clientIp)) {
            try {
                IpLocation ipLocation = IpParseUtil.parseIpLocation(clientIp);
                if (Objects.nonNull(ipLocation)) {
                    String ipLocationStr = ipLocation.getCountry() + " "
                            + ipLocation.getProvince() + " "
                            + ipLocation.getCity();
                    sendTrace.setLastIpLocation(ipLocationStr);
                }
            } catch (Exception e) {
                log.error("traceRecord get ip location failed");
            }
        }
        saveOrUpdate(sendTrace);
    }


    /**
     * 获取邮件跟踪地址
     *
     * @return 返回邮件跟踪的URL地址
     */
    public String getTraceAddress() {
        if (CharSequenceUtil.isNotBlank(mailTraceUrl) && !mailTraceUrl.endsWith("/")) {
            return mailTraceUrl + "/";
        }
        return mailTraceUrl;
    }

    /**
     * 根据邮件ID列表物理删除追踪记录
     * @param mailIds 邮件ID列表
     */
    public void deleteByMailIds(java.util.List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<MailSendTrace>()
                .in(MailSendTrace::getTraceMailId, mailIds));
    }
}
