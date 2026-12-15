package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizExportOrderFinanceMapper;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysBaseDataService;
import org.springframework.stereotype.Service;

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
public class BizExportOrderFinanceService extends ServiceImpl<BizExportOrderFinanceMapper, BizExportOrderFinance> {

    @Resource
    private SysBaseDataService sysBaseDataService;

    @Resource
    private SysBankAccountService sysBankAccountService;

    /**
     * 增加财务信息
     *
     * @param exportOrdId 订单id
     * @param finance     财务信息
     */
    public void insert(Long exportOrdId, BizExportOrderFinance finance) {
        if (Objects.isNull(finance)) {
            return;
        }
        finance.setId(null);
        finance.setExportOdId(exportOrdId);
        save(finance);
    }

    /**
     * 根据订单id获取财务信息
     *
     * @param exportOrdId 出口订单
     * @return 财务信息
     */
    public BizExportOrderFinance getFinanceByExportOrdId(Long exportOrdId) {
        LambdaQueryWrapper<BizExportOrderFinance> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderFinance>()
                        .eq(BizExportOrderFinance::getExportOdId, exportOrdId);
        BizExportOrderFinance finance = getOne(queryWrapper);
        return Objects.isNull(finance) ? new BizExportOrderFinance() : finance;
    }

    /**
     * 根据订单id集合获取财务信息
     *
     * @param exportOdIdList 出口订单id集合
     * @return 财务信息
     */
    public List<BizExportOrderFinance> getFinanceByExportOrdIdList(List<Long> exportOdIdList) {
        if (CollUtil.isEmpty(exportOdIdList)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<BizExportOrderFinance> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderFinance>()
                        .in(BizExportOrderFinance::getExportOdId, exportOdIdList);
        return list(queryWrapper);
    }

    /**
     * 财务新更新
     *
     * @param exportOrdId 订单id
     * @param finance     财务信息
     */
    public void edit(Long exportOrdId, BizExportOrderFinance finance) {
        if (Objects.isNull(finance)) {
            LambdaQueryWrapper<BizExportOrderFinance> queryWrapper =
                    new LambdaQueryWrapper<BizExportOrderFinance>()
                            .eq(BizExportOrderFinance::getExportOdId, exportOrdId);
            remove(queryWrapper);
            return;
        }

        finance.setExportOdId(exportOrdId);
        // 修改
        if (Objects.nonNull(finance.getId())) {
            updateById(finance);
            return;
        }

        // 新增
        insert(exportOrdId, finance);
    }

    /**
     * 出口订单-财务信息校验
     *
     * @param finance 财务信息
     * @return 是否错误
     */
    public BaseResult<String> checkFinance(BizExportOrderFinance finance) {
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
    private BaseResult<String> checkCollectionAccount(BizExportOrderFinance finance) {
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
}
