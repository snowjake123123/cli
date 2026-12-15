package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.BizSalesPerformanceGraphReqVo;
import com.huake.erp.business.vo.resp.BizCrmAssetVal;
import com.huake.erp.business.vo.resp.BizReceivedPerformance;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Mapper
public interface BizSalesPerformanceGraphMapper {

    /**
     * 客户资产
     *
     * @param reqVo 请求参数
     * @return 数据结果集
     */
    @DataScope(tableAlias = "ccu", tableColumn = "user_id")
    List<BizCrmAssetVal> getCrmAssetVal(@Param("reqVo") BizSalesPerformanceGraphReqVo reqVo);

    /**
     * 到账业绩金额
     *
     * @param reqVo 请求参数
     * @return 数据结果集
     */
    @DataScope(tableAlias = "t", tableColumn = "createBy")
    List<BizReceivedPerformance> getReceivedPerformances(@Param("reqVo") BizSalesPerformanceGraphReqVo reqVo);
}
