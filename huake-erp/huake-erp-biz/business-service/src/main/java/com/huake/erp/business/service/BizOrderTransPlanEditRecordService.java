package com.huake.erp.business.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizOrderTransPlanEditRecordMapper;
import com.huake.erp.business.entity.BizOrderTransPlanEditRecord;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditRecordReqVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 订单运输方案 服务实现类
 *
 * @author heyangyang
 * @since 2023-05-23
 */
@Service
public class BizOrderTransPlanEditRecordService extends ServiceImpl<BizOrderTransPlanEditRecordMapper, BizOrderTransPlanEditRecord> {


    public Page<BizOrderTransPlanEditRecord> getPage(BizOrderTransPlanEditRecordReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        LambdaQueryWrapper<BizOrderTransPlanEditRecord> queryWrapper = new LambdaQueryWrapper<BizOrderTransPlanEditRecord>()
                .eq(BizOrderTransPlanEditRecord::getCardId, reqVo.getCardId())
                .eq(BizOrderTransPlanEditRecord::getOrgId, reqVo.getOrgId())
                .orderByDesc(BizOrderTransPlanEditRecord::getOperatorTime);
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            queryWrapper.and(q -> {
                String keyword = reqVo.getKeyword();
                q.like(BizOrderTransPlanEditRecord::getOperatorName, keyword)
                        .or().like(BizOrderTransPlanEditRecord::getAddressee, keyword)
                        .or().like(BizOrderTransPlanEditRecord::getRecipient, keyword);
            });
        }
        return page(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()),
                queryWrapper);
    }

    public void saveRecords(List<BizOrderTransPlanEditRecord> records, SecurityUserInfo user) {
        Date date = new Date();
        records.forEach(r -> {
            r.setId(IdWorker.getId());
            r.setOperatorId(user.getUserId());
            r.setOperatorName(user.getRealName());
            r.setOperatorTime(date);
            r.setOrgId(user.getOrgId());
            r.setTenantId(user.getTenantId());
        });
        saveBatch(records);
    }
}
