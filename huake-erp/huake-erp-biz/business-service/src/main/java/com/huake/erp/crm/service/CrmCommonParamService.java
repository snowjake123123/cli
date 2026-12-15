package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.BooleanUtil;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.NumberConstants;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 参数以及返回值公共处理类
 *
 * @author heyangyang
 * @since 2024-05-21
 */
@Service
public class CrmCommonParamService {

    /**
     * 未联系天数以及未跟进天数处理
     *
     * @param releaseHighSea 是否释放公海
     * @param records        数据
     */
    public static void handlerReleaseData(Boolean releaseHighSea, List<CrmCustomerListVo> records) {
        if (BooleanUtil.isFalse(releaseHighSea) || CollUtil.isEmpty(records)) {
            for (CrmCustomerListVo r : records) {
                if (Objects.nonNull(r.getContactTime())) {
                    r.setDaysNotContacted(DateUtil.between(new Date(), r.getContactTime(), DateUnit.DAY));
                }
                r.setReleaseDate(null);
                r.setFollowUpPeriod(null);
            }
            return;
        }
        // 计算跟进期限
        for (CrmCustomerListVo r : records) {
            if (Objects.nonNull(r.getReleaseDate())) {
                long followUpPeriod = DateUtil.between(r.getReleaseDate(), new Date(), DateUnit.DAY);
                r.setFollowUpPeriod(followUpPeriod);
                if (followUpPeriod < NumberConstants.LONG_ONE) {
                    r.setFollowUpPeriod(NumberConstants.LONG_ONE);
                }
            }
        }
    }

}
