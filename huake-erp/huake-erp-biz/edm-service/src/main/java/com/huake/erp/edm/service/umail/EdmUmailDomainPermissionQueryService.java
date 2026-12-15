package com.huake.erp.edm.service.umail;

import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.edm.dao.umail.EdmUmailDomainMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import org.springframework.stereotype.Service;

/**
 * 域名管理查询服务类
 *
 * @author heyangyang
 * @since 2026-07-28
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.EDM_UMAIL_DOMAIN)
@Service
public class EdmUmailDomainPermissionQueryService extends AbstractOrderQueryService<EdmUmailDomainMapper, EdmUmailDomain> {
}
