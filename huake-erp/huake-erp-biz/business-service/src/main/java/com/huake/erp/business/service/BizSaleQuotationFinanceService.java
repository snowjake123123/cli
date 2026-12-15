package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSaleQuotationFinanceMapper;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.system.service.SysBankAccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 出口订单财务信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
public class BizSaleQuotationFinanceService extends ServiceImpl<BizSaleQuotationFinanceMapper, BizSaleQuotationFinance> {

    @Resource
    private SysBankAccountService sysBankAccountService;

    /**
     * 增加财务信息
     *
     * @param orderId 订单id
     * @param finance 财务信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(Long orderId, BizSaleQuotationFinance finance) {
        if (Objects.isNull(finance)) {
            return;
        }
        finance.setId(null);
        finance.setOrderId(orderId);
        save(finance);
    }

    /**
     * 根据订单id获取财务信息
     *
     * @param orderId 出口订单
     * @return 财务信息
     */
    public BizSaleQuotationFinance getFinanceByOrderId(Long orderId) {
        LambdaQueryWrapper<BizSaleQuotationFinance> queryWrapper =
                new LambdaQueryWrapper<BizSaleQuotationFinance>()
                        .eq(BizSaleQuotationFinance::getOrderId, orderId);
        BizSaleQuotationFinance finance = getOne(queryWrapper);
        return Objects.isNull(finance) ? new BizSaleQuotationFinance() : finance;
    }

    /**
     * 根据订单id集合获取财务信息
     *
     * @param exportOdIdList 出口订单id集合
     * @return 财务信息
     */
    public List<BizSaleQuotationFinance> getFinanceByExportOrdIdList(List<Long> exportOdIdList) {
        if (CollUtil.isEmpty(exportOdIdList)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<BizSaleQuotationFinance> queryWrapper =
                new LambdaQueryWrapper<BizSaleQuotationFinance>()
                        .in(BizSaleQuotationFinance::getOrderId, exportOdIdList);
        return list(queryWrapper);
    }

    /**
     * 财务新更新
     *
     * @param orderId 订单id
     * @param finance 财务信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void edit(Long orderId, BizSaleQuotationFinance finance) {
        if (Objects.isNull(finance)) {
            LambdaQueryWrapper<BizSaleQuotationFinance> queryWrapper =
                    new LambdaQueryWrapper<BizSaleQuotationFinance>()
                            .eq(BizSaleQuotationFinance::getOrderId, orderId);
            remove(queryWrapper);
            return;
        }

        finance.setOrderId(orderId);
        // 修改
        if (Objects.nonNull(finance.getId())) {
            updateById(finance);
            return;
        }

        // 新增
        insert(orderId, finance);
    }

    /**
     * 报价单财务信息校验
     *
     * @param finance 财务信息
     * @return 是否错误
     */
    public BaseResult<String> checkFinance(BizSaleQuotationFinance finance) {
        if (Objects.isNull(finance)) {
            return null;
        }

        // 业务账户
        return checkCollectionAccount(finance);
    }

    /**
     * 财务信息-业务账户校验
     *
     * @param finance 财务信息
     * @return 是否正确
     */
    private BaseResult<String> checkCollectionAccount(BizSaleQuotationFinance finance) {
        if (Objects.nonNull(finance.getCollectionAccountId())) {
            SysBankAccount bankAccount = sysBankAccountService.getById(finance.getCollectionAccountId());
            if (Objects.isNull(bankAccount)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_BANK_ACCOUNT_NO_EXIST);
            }
            if (Objects.equals(bankAccount.getAccountStatus(), EnableDisableEnum.DISABLE.getValue())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_BANK_ACCOUNT_STATUS_ERROR);
            }
        }
        return null;
    }

    /**
     * 删除报价单的财务信息
     *
     * @param ids 订单id列表
     */
    public void delFinancialInfoWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizSaleQuotationFinance>()
                .in(BizSaleQuotationFinance::getOrderId, ids));
    }
}
