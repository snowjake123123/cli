package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizInventoryReminderOrderMapper;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 入库提醒单查询服务类
 *
 * @author heyangyang
 * @since 2025-09-05
 */

@PanoramaTemplateData(billType = BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET)
@Service
public class BizInventoryReminderOrderPermissionQueryService extends AbstractOrderQueryService<BizInventoryReminderOrderMapper, BizInventoryReminderOrder>
        implements IPanoramaService {

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
