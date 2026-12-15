package com.huake.erp.system.date;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.vo.resp.CrmRemovalExcessStorageCapacityRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author heyangyang
 * @since 2024-12-10
 */
public class DateSortTest {

    @Test
    public void test() {
        List<CrmRemovalExcessStorageCapacityRespVo> dates = new ArrayList<>();
        CrmRemovalExcessStorageCapacityRespVo vo = new CrmRemovalExcessStorageCapacityRespVo();
        vo.setContactTime(new Date());
        dates.add(vo);
        CrmRemovalExcessStorageCapacityRespVo vo1 = new CrmRemovalExcessStorageCapacityRespVo();
        dates.add(vo1);
        CrmRemovalExcessStorageCapacityRespVo vo2 = new CrmRemovalExcessStorageCapacityRespVo();
        dates.add(vo2);
        CrmRemovalExcessStorageCapacityRespVo vo3 = new CrmRemovalExcessStorageCapacityRespVo();
        dates.add(vo3);
        dates.add(dates.get(0));

        CrmRemovalExcessStorageCapacityRespVo vo4 = new CrmRemovalExcessStorageCapacityRespVo();
        vo4.setContactTime(DateUtil.offsetHour(new Date(), 1));
        dates.add(vo4);
        for (int i = 0; i < 100; i++) {
            CrmRemovalExcessStorageCapacityRespVo vo5 = new CrmRemovalExcessStorageCapacityRespVo();
            dates.add(vo5);
        }
        dates.sort((o1, o2) -> {
            if (Objects.isNull(o1.getContactTime())) {
                return NumberConstants.MINUS_ONE;
            }
            if (Objects.isNull(o2.getContactTime())) {
                return NumberConstants.ONE;
            }
            return o2.getContactTime().compareTo(o1.getContactTime());
        });


//        List<Integer> list = new ArrayList<>();
//        // 添加一些整数，包括可能导致问题的值
//        list.add(1);
//        list.add(2);
//        list.add(3);
//        list.add(4);
//        for (int i = 0; i < 100; i++) {
//            list.add(i);
//        }
//
//        try {
//            // 使用一个故意破坏契约的比较器进行排序
//            list.sort((o1, o2) -> {
//                // 这个比较器在o1 == 2 && o2 == 3 或 o1 == 3 && o2 == 2时违反了比较器契约
//                if (o1 == 2 && o2 == 3) {
//                    return 1; // 返回正数表示o1 > o2
//                } else if (o1 == 3 && o2 == 2) {
//                    return -1; // 返回负数表示o1 < o2
//                }
//                // 其他情况下正常比较
//                return Integer.compare(o1, o2);
//            });
//
//            System.out.println("Sorted list: " + list);
//        } catch (IllegalArgumentException e) {
//            System.err.println("Caught expected exception: " + e.getMessage());
//            e.printStackTrace();
//        }
    }

}
