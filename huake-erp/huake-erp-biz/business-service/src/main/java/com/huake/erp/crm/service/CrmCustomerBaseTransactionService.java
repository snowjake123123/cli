package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * 主方法没有事务，局部需要用到事务的处理服务类
 *
 * @author heyangyang
 * @since 2025-11-29
 */

@Service
@Slf4j
public class CrmCustomerBaseTransactionService extends ServiceImpl<CrmCustomerBaseMapper, CrmCustomerBase> {
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Lazy
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;

    /**
     * 单独抽取核心数据库更新操作，加小事务（仅包含必须原子性的更新）
     *
     * @param crmCustomerBaseUpd        更新的客户基础信息
     * @param upsertVo                  客户信息
     * @param customerId                客户id
     * @param chargeUsers               客户负责人
     * @param updatePart                是否部分修改
     * @param user                      当前用户
     * @param customerIdList            客户id
     * @param oldCustomerChargeuserList 旧客户分管人
     */
    @Transactional(rollbackFor = Exception.class)
    public void doUpdateInTransaction(CrmCustomerBase crmCustomerBaseUpd, CrmCustomerUpsertVo upsertVo, Long customerId,
                                      List<CrmChargeUser> chargeUsers, boolean updatePart, SecurityUserInfo user,
                                      List<Long> customerIdList, List<CrmChargeUserVo> oldCustomerChargeuserList) {
        // 1. 更新客户基础信息（加行锁的核心操作）
        baseMapper.updateByPrimaryKeySelectiveTmp(crmCustomerBaseUpd, Collections.singletonList(customerId));
        log.info("客户信息更新中：{}, 客户基础信息更新完成", crmCustomerBaseUpd.getCustomerCode());

        // 2. 更新客户详细信息（必须和基础信息原子性，否则可能数据不一致）
        upsertVo.getCrmCustomerDetail().setCustomerId(customerId);
        crmCustomerDetailService.update(upsertVo.getCrmCustomerDetail(), user);
        log.info("客户信息更新中：{}, 客户详细信息更新完成", crmCustomerBaseUpd.getCustomerCode());

        // 3. 更新客户分管人信息（原子性要求高，需和基础信息一起提交）
        crmChargeUserService.upsertBatch(Collections.singletonList(customerId), chargeUsers);
        log.info("客户信息更新中：{}, 客户分管人信息更新完成", crmCustomerBaseUpd.getCustomerCode());

        // 4、 其他单据处理、标签更新、档案率计算、附件更新、
        crmCustomerBaseService.handlerOtherInfo(customerId, upsertVo, updatePart);
        crmCustomerTagService.updateByCustomerId(customerId, upsertVo.getCrmCustomerBase().getCustomerTags(), user);
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(customerIdList, CrmCompletionRateEnum.CUSTOMER_UPDATE);
        sysFileService.updateFileRelated(upsertVo.getFileReq(), null);
        crmCustomerBaseTwoService.handlerSendMessage(customerIdList, chargeUsers, user, oldCustomerChargeuserList);
    }

}
