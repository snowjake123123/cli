package com.huake.erp.hr.service.scheme;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.PerfSchemeContentMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-07
 */
@Service
public class PerfSchemeContentService extends ServiceImpl<PerfSchemeContentMapper, PerfSchemeContent> {

    /**
     * 获取考核方案考核细则
     *
     * @param schemeIds 方案id
     * @return 考核细则列表
     */
    public List<PerfSchemeContent> listBySchemeIds(List<Long> schemeIds) {
        if (CollUtil.isEmpty(schemeIds)) {
            return Lists.newArrayList();
        }

        return baseMapper.selectBySchemeIdsIgnoreUser(schemeIds);
    }

}
