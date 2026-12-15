package com.huake.erp.job.jobhandler.crm;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.crm.dao.CrmCustomerBrowsingHistoryMapper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 定时删除客户浏览记录
 *
 * @author heyangyang
 * @since 2023-08-24
 */
@Slf4j
@Component
public class CustomerBrowsingHistoryJob {
    @Resource
    private CrmCustomerBrowsingHistoryMapper crmCustomerBrowsingHistoryMapper;

    /**
     * 删除客户浏览历史数据
     */
    @XxlJob("deleteCustomerBrowsingHistory")
    public void deleteCustomerBrowsingHistory() {
        DateTime startDate = DateUtil.beginOfDay(new Date());
        crmCustomerBrowsingHistoryMapper.removeCustomerBrowsingHistory(startDate);
    }
}
