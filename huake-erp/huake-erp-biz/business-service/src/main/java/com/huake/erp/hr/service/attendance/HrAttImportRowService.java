package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 考勤导入来源行批量写入服务。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Slf4j
@Service
public class HrAttImportRowService extends ServiceImpl<HrAttImportRowMapper, HrAttImportRow> {

    /**
     * 每500行使用一条多值INSERT，主键由MyBatis-Plus集合参数处理器生成。
     *
     * @param rows 来源行
     * @return 是否全部成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean saveRows(List<HrAttImportRow> rows) {
        // 仅按SQL大小分片，不在片内逐行发送数据库请求。
        for (List<HrAttImportRow> part : CollUtil.split(rows, NumberConstants.FIVE_HUNDRED)) {
            baseMapper.insertRows(part);
        }
        log.debug("考勤导入来源行批量新增完成，rows={}", rows.size());
        return true;
    }

    /**
     * 每500行使用一条CASE UPDATE，仅回写处理字段，不重复传输来源大JSON。
     *
     * @param rows 来源行
     * @return 是否全部成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRows(List<HrAttImportRow> rows) {
        for (List<HrAttImportRow> part : CollUtil.split(rows, NumberConstants.FIVE_HUNDRED)) {
            baseMapper.updateRows(part);
        }
        log.debug("考勤导入来源行批量更新完成，rows={}", rows.size());
        return true;
    }
}
