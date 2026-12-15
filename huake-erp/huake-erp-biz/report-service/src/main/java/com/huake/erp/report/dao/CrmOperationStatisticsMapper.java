package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.vo.req.CrmOperationStatisticNewReqVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticBaseRespVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticRespVo;
import com.huake.erp.crm.vo.resp.MailFollowUpContactRespVo;
import com.huake.erp.crm.vo.resp.MailFollowUpRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author xiaokang
 * @since 2023-08-23
 */
@Mapper
public interface CrmOperationStatisticsMapper extends BaseMapper<CrmOperationStatisticVo> {

    /**
     * 用户信息
     *
     * @param request 请求参数
     * @return 用户信息
     */
    @DataScope(tableAlias = "u", tableColumn = "user_id")
    List<CrmOperationStatisticVo> user(@Param("reqVo") CrmOperationStatisticNewReqVo request);

    /**
     * 新增客户
     *
     * @param reqVo 请求参数
     * @return 新增客户
     */
    @DataScope(tableAlias = "base", tableColumn = "create_by")
    List<CrmOperationStatisticVo> newCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 优化客户
     *
     * @param reqVo 请求参数
     * @return 优化客户
     */
    List<CrmOperationStatisticVo> optimizeCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 未建档潜客数
     *
     * @param reqVo 请求参数
     * @return 未建潜客数
     */
    @DataScope(tableAlias = "account", tableColumn = "user_id")
    List<CrmOperationStatisticVo> undocumentedCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 未建档客户数
     *
     * @param reqVo 请求参数
     * @return 未建潜客数
     */
    @DataScope(tableAlias = "account", tableColumn = "user_id")
    List<CrmOperationStatisticVo> unArchivesCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 私海客户数量
     *
     * @param reqVo 请求参数
     * @return 私海客户数
     */
    @DataScope(tableAlias = "cu", tableColumn = "user_id")
    List<CrmOperationStatisticVo> privateSeaCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 获取公海客户数
     *
     * @param reqVo 请求参数
     * @return 公海客户数
     */
    @DataScope(tableAlias = "base", tableColumn = "create_by")
    List<CrmOperationStatisticVo> openSeaCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 领取/释放/强开客户获取
     *
     * @param reqVo 请求参数
     * @return 领取/释放/强开客户获取
     */
    @DataScope(tableAlias = "record", tableColumn = "user_id")
    List<CrmOperationStatisticVo> operateCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 档案完善率
     *
     * @param reqVo 请求参数
     * @return 档案完善率数据
     */
    @DataScope(tableAlias = "cu", tableColumn = "user_id")
    List<CrmOperationStatisticVo> archivesRateCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 邮件跟进客户数
     *
     * @param reqVo 请求参数
     * @return 邮件跟进客户数
     */
    @DataScope(tableAlias = "base", tableColumn = "create_by")
    List<CrmOperationStatisticVo> mailCountCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 联系记录跟进数
     *
     * @param reqVo 请求参数
     * @return 联系记录跟进数
     */
    @DataScope(tableAlias = "record", tableColumn = "create_by")
    List<CrmOperationStatisticVo> contactRecordCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    @DataScope(tableAlias = "record", tableColumn = "create_by")
    List<MailFollowUpRespVo> allContactRecordByCustomer(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);


    /**
     * 客户统计数据
     *
     * @param reqVo 请求参数
     * @return 客户统计数据
     */
    @DataScope(tableAlias = "cu", tableColumn = "user_id")
    CustomerStatisticRespVo customerStatistic(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 客户跟进统计数据
     *
     * @param reqVo 请求参数
     * @return 客户跟进统计
     */
    @DataScope(tableAlias = "record", tableColumn = "create_by")
    List<CustomerStatisticBaseRespVo> customerFollowStatistic(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 查询发件数量
     *
     * @param reqVo 请求参数
     */
    @DataScope(tableAlias = "info", tableColumn = "create_by")
    List<MailFollowUpRespVo> selectMailInfo(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);

    /**
     * 查询客户以及邮箱信息
     *
     * @param reqVo 请求参数
     */
    List<MailFollowUpContactRespVo> selectMailContactInfo(@Param("reqVo") CrmOperationStatisticNewReqVo reqVo);
}
