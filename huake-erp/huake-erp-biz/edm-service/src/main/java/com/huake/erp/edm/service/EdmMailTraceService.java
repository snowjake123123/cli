package com.huake.erp.edm.service;


import cn.hutool.core.net.Ipv4Util;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.IpParseUtil;
import com.huake.erp.edm.constant.EdmConstant;
import com.huake.erp.edm.dao.EdmMailTraceMapper;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import com.huake.erp.model.edm.entity.EdmMailTrace;
import com.huake.erp.model.edm.entity.EdmTraceConfig;
import com.huake.erp.user.entity.IpLocation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author xiaokang
 * @since 2024-07-19
 */
@Service
public class EdmMailTraceService extends ServiceImpl<EdmMailTraceMapper, EdmMailTrace> {


    @Resource
    private EdmEmailSendingService edmEmailSendingService;


    @Resource
    private EdmTraceConfigService edmTraceConfigService;

    /**
     * 保存邮件追踪记录
     *
     * @param sendId 邮件的唯一标识符
     */
    @Transactional
    public String traceRecord(Long sendId, HttpServletRequest request) {
        EdmEmailSending edmEmailSending = edmEmailSendingService.getBaseMapper().getEdmEmailSendingById(sendId);
        if (Objects.isNull(edmEmailSending)) {
            return EdmConstant.TRACE_IMG;
        }
        Long orgId = edmEmailSending.getOrgId();
        EdmTraceConfig edmTraceConfig = edmTraceConfigService.querySwitch(orgId);
        if (edmTraceConfig == null || !edmTraceConfig.getTraceSwitch()) {
            return EdmConstant.TRACE_IMG;
        }

        // 保存记录
        Date openTime = new Date();
        EdmMailTrace mailTrace = new EdmMailTrace();
        mailTrace.setRecordId(IdWorker.getId());
        mailTrace.setSendId(sendId);
        mailTrace.setReadTime(openTime);

        String clientIp = ServletUtil.getClientIP(request);
        mailTrace.setIpAddress(clientIp);
        if (CharSequenceUtil.isNotBlank(clientIp) && !Ipv4Util.isInnerIP(clientIp)) {
            try {
                IpLocation ipLocation = IpParseUtil.parseIpLocation(clientIp);
                if (Objects.nonNull(ipLocation)) {
                    String ipLocationStr = ipLocation.getCountry() + " "
                            + ipLocation.getProvince() + " "
                            + ipLocation.getCity();
                    mailTrace.setIpLocation(ipLocationStr);
                }
            } catch (Exception e) {
                log.error("edm traceRecord get ip location failed");
            }
        }
        // 更新记录
        baseMapper.saveRecord(mailTrace);
        edmEmailSendingService.updateOpenStatus(sendId, 1, openTime);
        return EdmConstant.TRACE_IMG;
    }


    /**
     * 营销发送记录打开记录查询
     *
     * @param sendId 发送记录id
     * @return 打开记录
     */
    public List<EdmMailTrace> getRecordBySendId(Long sendId) {
        return baseMapper.getRecordBySendId(sendId);
    }

}
