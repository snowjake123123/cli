package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysSortUpsertVo;
import com.huake.erp.model.system.vo.req.SysSortVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SysDataCommonService {
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private SysMeteringUnitService meteringUnitService;
    @Resource
    private SysAuxiliaryService auxiliaryService;

    public BaseResult<Object> sort(SysSortUpsertVo sortUpsertVo) {
        List<SysSortVo> sortVos = sortUpsertVo.getSortVos();
        if (CollUtil.isNotEmpty(sortVos)) {
            sort(sortVos);
            //0基础资料1辅助资料2计量单位
            if (sortUpsertVo.getDataType() == 0) {
                baseDataService.sort(sortVos);
            }
            if (sortUpsertVo.getDataType() == 1) {
                auxiliaryService.sort(sortVos);
            }
            if (sortUpsertVo.getDataType() == 2) {
                meteringUnitService.sort(sortVos);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 对给定的SortVo列表进行排序
     *
     * @param sortVos 需要排序的SortVo列表
     */
    private void sort(List<SysSortVo> sortVos) {
        List<Integer> sorts = sortVos.stream().map(SysSortVo::getSort).filter(Objects::nonNull).toList();
        // 从sortVos列表中提取出所有的sort值，并将其存储到sorts列表中
        AtomicInteger minSort = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(sorts)) {
            minSort.set(CollUtil.min(sorts));
        }
        // 从sorts列表中找到最小的sort值，并将其赋值给minSort变量
        for (int i = sortVos.size(); i > 0; i--) {
            SysSortVo sortVo = sortVos.get(i - 1);
            // 从sortVos列表中获取最后一个个元素，此元素为与前端商议的最小排序元素
            // 将minSort的值赋值给sortVo的sort属性
            // 将minSort的值加1
            sortVo.setSort(minSort.getAndIncrement());
        }
    }
}
