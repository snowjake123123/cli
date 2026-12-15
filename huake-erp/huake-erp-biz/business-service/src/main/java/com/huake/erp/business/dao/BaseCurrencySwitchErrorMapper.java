package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchError;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本位币切换异常清单(BizBaseCurrencySwitchError)表数据库访问层
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Mapper
public interface BaseCurrencySwitchErrorMapper extends BaseMapper<BizBaseCurrencySwitchError> {

}
