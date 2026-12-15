package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerBaseFunnelVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户漏斗筛选mapper
 *
 * @author heyangyang
 * @since 2024-04-26
 */
@Mapper
public interface CrmCustomerBaseFunnelMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 获取我的客户数量
     *
     * @param paramVo 请求数据
     * @return 我的客户数量
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Integer countMyCustomer(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户来源
     *
     * @param paramVo 请求参数
     * @return 客户来源
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerSource(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 查询监管客户来源
     *
     * @param paramVo 查询条件
     * @return
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerMonitorSource(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取公海客户、静默客户来源
     *
     * @param paramVo 请求参数
     * @return 客户来源
     */
    List<String> selectOpenPoolCustomerSource(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取黑名单客户来源
     *
     * @param paramVo 请求参数
     * @return 客户来源
     */
    List<String> selectBlackListCustomerSource(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 根据条件获取用户id
     *
     * @param paramVo 查询条件
     * @return 用户信息
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectUserId(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 查询监管客户
     *
     * @param paramVo
     * @return
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectMonitorUser(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户成交状态
     *
     * @param paramVo 请求参数
     * @return 客户成交状态
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectDealStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户成交状态
     *
     * @param paramVo 请求参数
     * @return 客户成交状态
     */
    List<String> selectCustomerMonitorDealStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取跟进状态
     *
     * @param paramVo 查询条件
     * @return 跟进状态
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取监管客户跟进状态
     *
     * @param paramVo 查询条件
     * @return 跟进状态
     */
    List<String> selectCustomerMonitorTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户等级
     *
     * @param paramVo 查询条件
     * @return 客户等级
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Integer> selectLevel(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取监管客户等级
     *
     * @param paramVo 查询条件
     * @return 客户等级
     */
    List<Integer> selectCustomerMonitorLevel(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户类型
     *
     * @param paramVo 查询条件
     * @return 客户类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取监管客户类型
     *
     * @param paramVo 查询条件
     * @return 客户类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerMonitorCustomerType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户业务类型
     *
     * @param paramVo 查询条件
     * @return 客户业务类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectBusinessType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取监管客户业务类型
     *
     * @param paramVo 查询条件
     * @return 客户业务类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerMonitorBusinessType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取客户业务类型
     *
     * @param paramVo 查询条件
     * @return 客户业务类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectCustomerTagName(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取监管客户业务类型
     *
     * @param paramVo 查询条件
     * @return 客户业务类型
     */
    List<String> selectCustomerMonitorCustomerTagName(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectOpenPoolCustomerTagName(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectBlackCustomerTagName(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectOpenPoolDealStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectBlackListDealStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectOpenPoolTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectBlackListTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 冲突查询跟进状态漏斗筛选
     *
     * @param paramVo 查询条件
     * @return 跟进状态
     */
    List<String> selectCustomerConflictTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);
    /**
     * 我的收藏跟进状态漏斗筛选
     *
     * @param paramVo 查询条件
     * @return 跟进状态
     */
    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    List<String> selectCustomerCollectTraceStatus(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<Integer> selectOpenPoolLevel(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<Integer> selectBlackListLevel(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectOpenPoolCustomerType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectBlackListCustomerType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectOpenPoolBusinessType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<String> selectBlackListBusinessType(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    List<Long> selectOpenPoolUserId(@Param("record") CrmCustomerBaseFunnelVo paramVo);

    /**
     * 获取跟单员漏斗
     *
     * @param paramVo 查询条件
     * @return 客户类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectFollowIds(@Param("record") CrmCustomerBaseFunnelVo paramVo);

}
