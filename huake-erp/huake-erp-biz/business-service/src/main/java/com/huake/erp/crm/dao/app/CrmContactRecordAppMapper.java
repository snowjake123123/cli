package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.vo.resp.CrmContactRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 移动端 客户mapper
 *
 * @author heyangyang
 * @since 2024-01-23
 */

@Mapper
public interface CrmContactRecordAppMapper extends BaseMapper<CrmContactRecord> {

    /**
     * 根据主键id获取联系记录详细信息
     *
     * @param recordId 主键id
     * @return 联系记录详细信息
     */
    CrmContactRecordRespVo getDetailByRecordId(@Param("recordId") Long recordId);
}
