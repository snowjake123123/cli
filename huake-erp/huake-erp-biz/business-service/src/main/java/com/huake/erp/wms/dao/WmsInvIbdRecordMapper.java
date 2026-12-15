package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvIbdRecord;
import com.huake.erp.wms.vo.resp.inv.WmsInvIbdRecordVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 库存-入库记录(WmsInvIbdRecord)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Mapper
public interface WmsInvIbdRecordMapper extends BaseMapper<WmsInvIbdRecord> {

    /**
     * 查询入库记录
     *
     * @param ibdIdList 入库记录ID
     * @return entity list
     */
    List<WmsInvIbdRecordVo> queryIbd(@Param("ibdIdList") Collection<Long> ibdIdList);

    List<WmsInvIbdRecordVo> queryIbdByInvIdList(@Param("invIds") List<Long> invIdList);

}

