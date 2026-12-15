package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizDomesticOrderFinancialInfoMapper;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.vo.req.BizDomesticOrderFinancialInfoAdd;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysBaseDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 内销订单财务信息表服务实现类
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Service
@Slf4j
public class BizDomesticOrderFinancialInfoService extends ServiceImpl<BizDomesticOrderFinancialInfoMapper,
        BizDomesticOrderFinancialInfo> {

    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysBankAccountService sysBankAccountService;

    /**
     * 新增内销订单的财务信息
     *
     * @param financialInfo 订单财务信息
     * @param orderId       订单id
     */
    public void addFinancialInfoWithOrder(BizDomesticOrderFinancialInfoAdd financialInfo, long orderId) {
        BizDomesticOrderFinancialInfo financialInfoEntity = new BizDomesticOrderFinancialInfo();
        BeanUtil.copyProperties(financialInfo, financialInfoEntity);
        financialInfoEntity.setOrderId(orderId);
        baseMapper.insert(financialInfoEntity);
    }

    /**
     * 修改内销订单的财务信息
     *
     * @param financialInfo 订单财务信息
     */
    public void updateFinancialInfo(BizDomesticOrderFinancialInfoAdd financialInfo) {
        BizDomesticOrderFinancialInfo financialInfoEntity = new BizDomesticOrderFinancialInfo();
        BeanUtil.copyProperties(financialInfo, financialInfoEntity);
        baseMapper.updateById(financialInfoEntity);
    }

    /**
     * 删除内销订单的财务信息
     *
     * @param ids 订单id列表
     */
    public void delFinancialInfoWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizDomesticOrderFinancialInfo>()
                .in(BizDomesticOrderFinancialInfo::getOrderId, ids));
    }

    /**
     * 实时更新财务信息
     *
     * @param id 订单id
     */
    public void frozenData(Long id) {
        BizDomesticOrderFinancialInfo financialInfo = baseMapper.selectOne(
                new LambdaQueryWrapper<BizDomesticOrderFinancialInfo>()
                        .eq(BizDomesticOrderFinancialInfo::getOrderId, id));
        //查询银行相关信息列表
        Long collectionAccountId = financialInfo.getCollectionAccountId();
        SysBankAccount sysBankAccount = sysBankAccountService.getById(collectionAccountId);
        buildData(financialInfo, sysBankAccount);

        updateById(financialInfo);
    }

    private static void buildData(BizDomesticOrderFinancialInfo financialInfo,
                                  SysBankAccount sysBankAccount) {

        //更新银行相关信息
        if (ObjectUtil.isNotNull(sysBankAccount)
                && sysBankAccount.getAccountId().equals(financialInfo.getCollectionAccountId())) {
            financialInfo.setCollectionAccountName(sysBankAccount.getBankAccountType());
            financialInfo.setCollectionAccountName(sysBankAccount.getAccountName());
            financialInfo.setBankName(sysBankAccount.getBankName());
            financialInfo.setBankAccount(sysBankAccount.getBankAccount());
//            financialInfo.setBankAddress(sysBankAccount.getBankAddress());
        }

    }

    /**
     * 根据订单id获取财务信息
     *
     * @param orderId 订单id
     * @return 财务信息对象
     */
    public BizDomesticOrderFinancialInfo getFinancialInfoByOrderId(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizDomesticOrderFinancialInfo>()
                .eq(BizDomesticOrderFinancialInfo::getOrderId, orderId));
    }
}
