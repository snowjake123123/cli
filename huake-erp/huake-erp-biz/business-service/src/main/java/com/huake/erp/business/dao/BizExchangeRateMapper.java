package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.vo.req.BizExchangeRateReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * (BizExchangeRate)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-14
 */
@Mapper
public interface BizExchangeRateMapper extends BaseMapper<BizExchangeRate> {


    /**
     * 汇率列表查询
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    List<BizExchangeRate> getList(@Param("condition") BizExchangeRateReqVo reqVo);

}

