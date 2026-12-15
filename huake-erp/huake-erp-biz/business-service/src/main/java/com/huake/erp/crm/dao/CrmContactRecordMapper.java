package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmUserContactRecordVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户联系记录信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Mapper
public interface CrmContactRecordMapper extends BaseMapper<CrmContactRecord> {

    /**
     * 根据主键id获取联系记录详细信息
     *
     * @param recordId 主键id
     * @return 联系记录详细信息
     */
    CrmContactRecordRespVo getDetailByRecordId(@Param("recordId") Long recordId);

    /**
     * 根据用户id获取联系记录统计信息
     *
     * @param userIds 用户id
     * @param request 请求参数
     * @return 联系记录统计信息
     */
    List<CrmUserContactRecordVo> getRecordByUserIds(@Param("userIds") List<Long> userIds,
                                                    @Param("condition") CrmOperationStatisticReqVo request);

    List<CrmContactRecord> getRecordByContactIds(@Param("customerId") Long customerId, @Param("contactIds") List<Long> contactIds);

    /**
     * 跟进记录迁移：更新联系记录的关联客户和联系人
     */
    int updateForMigration(@Param("targetCustomerId") Long targetCustomerId,
                           @Param("targetContactId") Long targetContactId,
                           @Param("sourceCustomerId") Long sourceCustomerId,
                           @Param("sourceContactId") Long sourceContactId,
                           @Param("startTime") java.util.Date startTime,
                           @Param("endTime") java.util.Date endTime);

    /**
     * 跟进记录迁移：统计符合条件的 CRM 联系记录预计数量（非精确值）
     */
    @InterceptorIgnore(tenantLine = "true")
    int countForMigration(@Param("sourceCustomerId") Long sourceCustomerId,
                          @Param("sourceContactId") Long sourceContactId,
                          @Param("startTime") java.util.Date startTime,
                          @Param("endTime") java.util.Date endTime);
}
