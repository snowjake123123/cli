package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.crm.CrmFollowUpMethodStatisticReqVo;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.vo.resp.CrmFollowUpMethodMailStatisticRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author heyangyang
 * @since 2025-04-23
 */
@Mapper
public interface CrmFollowUpMethodMapper {

    /**
     * 统计邮件记录
     *
     * @param reqVo 查询条件
     * @return 邮件发送记录信息
     */
    List<CrmFollowUpMethodMailStatisticRespVo> countMailRecord(@Param("reqVo") CrmFollowUpMethodStatisticReqVo reqVo);

    /**
     * 联系记录查询
     *
     * @param reqVo 查询条件
     * @return 联系记录
     */
    List<CrmContactRecord> listContactRecord(@Param("reqVo") CrmFollowUpMethodStatisticReqVo reqVo);
}
