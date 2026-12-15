package com.huake.erp.mail.service;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

/**
 * 接收邮件查询服务类
 *
 * @author heyangyang
 * @since 2025-10-20
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.MAIL)
@Service
public class MailInfoPermissionQueryService extends AbstractOrderQueryService<MailInfoMapper, MailInfo> {
}
