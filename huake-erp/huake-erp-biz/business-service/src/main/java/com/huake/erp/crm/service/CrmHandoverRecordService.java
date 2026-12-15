package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmHandoverRecordMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmHandoverRecord;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmHandoverRecordPageVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户交接记录表 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-20
 */
@Service
public class CrmHandoverRecordService extends ServiceImpl<CrmHandoverRecordMapper, CrmHandoverRecord> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;

    /**
     * 批量新增交接记录
     *
     * @param customerIds           客户id集合
     * @param crmCustomerHandoverVo 交接内容
     * @param user                  用户
     */
    public void insertBatch(List<Long> customerIds, CrmCustomerHandoverVo crmCustomerHandoverVo,
                            SecurityUserInfo user) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        List<CrmCustomerBase> crmCustomerBaseList = crmCustomerBaseService.listByIds(customerIds);
        // 获取客户信息
        Map<Long, CrmCustomerBase> customerBaseMap =
                crmCustomerBaseList.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, Function.identity()));
        // 获取客户分管人信息
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        Map<Long, List<CrmChargeUserVo>> chargeUserMap =
                chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        List<CrmHandoverRecord> insertBatch = Lists.newArrayList();
        for (Long customerId : customerIds) {
            // 获取缓存数据
            CrmCustomerBase crmCustomerBase = customerBaseMap.get(customerId);
            CrmHandoverRecord handoverRecord = new CrmHandoverRecord();
            handoverRecord.setCustomerId(customerId);
            handoverRecord.setUserId(user.getUserId());
            handoverRecord.setUserName(user.getRealName());
            handoverRecord.setReson(crmCustomerHandoverVo.getReason());
            handoverRecord.setCurrentPersonInCharge(crmCustomerHandoverVo.getChargeUserName());
            handoverRecord.setHandoverTime(new Date());
            handoverRecord.setOrgId(user.getOrgId());
            handoverRecord.setTenantId(user.getTenantId());
            handoverRecord.setId(IdWorker.getId(handoverRecord));

            // 客户code
            if (Objects.nonNull(crmCustomerBase)) {
                handoverRecord.setCustomerCode(crmCustomerBase.getCustomerCode());
            }

            // 原分管人
            List<CrmChargeUserVo> crmChargeUserVos = chargeUserMap.get(customerId);
            if (CollUtil.isNotEmpty(crmChargeUserVos)) {
                String originalPersonInCharge = crmChargeUserVos
                        .stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(StrPool.COMMA));
                handoverRecord.setOriginalPersonInCharge(originalPersonInCharge);
            }

            insertBatch.add(handoverRecord);
        }
        baseMapper.saveBatch(insertBatch);
    }

    /**
     * 分页数据查询
     *
     * @param pageVo 检索条件
     * @return 交接数据
     */
    public BaseResult<Page<CrmHandoverRecord>> pageCrmOperationRecord(CrmHandoverRecordPageVo pageVo) {
        Page<CrmHandoverRecord> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<CrmHandoverRecord> result = baseMapper.pageCrmOperationRecord(page, pageVo);
        return BaseResult.ofSuccess(result);
    }
}
