package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsInvPriceResetRecordMapper;
import com.huake.erp.wms.entity.WmsInvPriceResetRecord;
import com.huake.erp.wms.vo.req.WmsInvBeginPeriodSettingReqVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 期初库存单价重置记录(WmsInvPriceResetRecord)表服务实现类
 *
 * @author kimi
 * @since 2024-05-13
 */
@Service
public class WmsInvPriceResetRecordService extends ServiceImpl<WmsInvPriceResetRecordMapper, WmsInvPriceResetRecord> {

    public List<WmsInvPriceResetRecord> selectList(WmsInvBeginPeriodSettingReqVo req) {
        return baseMapper.queryList(req);
    }
}
