package com.huake.erp.system.service.logistics;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysLogisticsTrackRecord;
import com.huake.erp.system.dao.SysLogisticsTrackRecordMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Service
public class SysLogisticsTrackRecordService extends ServiceImpl<SysLogisticsTrackRecordMapper, SysLogisticsTrackRecord> {

    public List<SysLogisticsTrackRecord> queryTrackRecord(List<String> numbers) {
        return baseMapper.queryTrackRecord(numbers);
    }
}
