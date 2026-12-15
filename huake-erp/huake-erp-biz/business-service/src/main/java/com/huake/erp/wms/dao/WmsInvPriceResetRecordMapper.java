package com.huake.erp.wms.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvPriceResetRecord;
import com.huake.erp.wms.vo.req.WmsInvBeginPeriodSettingReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 期初库存单价重置记录(WmsInvPriceResetRecord)表数据库访问层
 *
 * @author kimi
 * @since 2024-05-13
 */
@Mapper
public interface WmsInvPriceResetRecordMapper extends BaseMapper<WmsInvPriceResetRecord> {

    List<WmsInvPriceResetRecord> queryList(@Param("req") WmsInvBeginPeriodSettingReqVo req);
}

