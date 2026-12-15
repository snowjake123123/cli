package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceStubDetailMapper;
import com.huake.erp.fms.dao.FmsOutputInvoiceInfoMapper;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * 发票存根内容明细表(FmsInvoiceStubDetail)表服务实现类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Service
public class FmsInvoiceStubDetailService extends ServiceImpl<FmsInvoiceStubDetailMapper, FmsInvoiceStubDetail> {
    @Resource
    private FmsOutputInvoiceInfoMapper outputInvoiceInfoMapper;
    /**
     * 根据存根ID查询明细列表
     *
     * @param invoiceStubId 存根ID
     * @return 明细列表
     */
    public List<FmsInvoiceStubDetail> listByStubId(Long invoiceStubId) {
        return baseMapper.listByStubId(invoiceStubId);
    }

    /**
     * 根据存根ID批量逻辑删除明细
     *
     * @param invoiceStubIds 存根ID列表
     */
    public void deleteByStubIds(List<Long> invoiceStubIds) {
        if (CollUtil.isEmpty(invoiceStubIds)) {
            return;
        }
        baseMapper.deleteByStubIds(invoiceStubIds);
    }

    /**
     * 根据单个存根ID逻辑删除明细
     *
     * @param invoiceStubId 存根ID
     */
    public void deleteByStubId(Long invoiceStubId) {
        deleteByStubIds(Collections.singletonList(invoiceStubId));
    }


    /**
     * 检查发票存根是否存在有效引用
     * 有效引用定义：关联该存根的发票单据中，存在未反核销的正常核销记录
     *
     * @param invoiceNums 发票存根编号
     * @param orgId
     * @return true-存在有效引用，禁止操作；false-无有效引用，可操作
     */
    public boolean checkReferencedRecordWithOut(List<String> invoiceNums, Long orgId) {
        // 联表统计有效引用的发票数量
        int validCount = outputInvoiceInfoMapper.countValidReferenceByInvoiceNums(invoiceNums, orgId);
        // 大于0说明存在有效引用
        return validCount > 0;
    }

    public List<FmsInvoiceStubDetail> selectContentsByStubIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStubDetail>().in(FmsInvoiceStubDetail::getInvoiceStubId, idList));
    }
}
