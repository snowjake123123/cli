package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizEditRecord;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务修改记录表
 *
 * @author xiaokang
 * @since 2024-12-05
 */
@Mapper
public interface BizEditRecordMapper extends BaseMapper<BizEditRecord> {

    /**
     * 分页
     *
     * @param orderChangeRecord 入参
     * @return 查询结果
     */
    List<BizEditRecord> getList(@Param("condition") BizOrderChangeRecord orderChangeRecord);


    void insertBatch(@Param("records") List<BizEditRecord> bizEditRecords);

}

