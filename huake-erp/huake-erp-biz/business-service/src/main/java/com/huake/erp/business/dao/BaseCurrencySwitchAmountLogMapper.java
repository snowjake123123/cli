package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本位币切换重算明细(BizBaseCurrencySwitchAmountLog)表数据库访问层
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Mapper
public interface BaseCurrencySwitchAmountLogMapper extends BaseMapper<BizBaseCurrencySwitchAmountLog> {

}
