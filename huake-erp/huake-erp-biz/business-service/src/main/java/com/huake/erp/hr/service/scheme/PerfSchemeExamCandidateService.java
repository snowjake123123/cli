package com.huake.erp.hr.service.scheme;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.PerfSchemeExamCandidateMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-07
 */
@Service
public class PerfSchemeExamCandidateService
        extends ServiceImpl<PerfSchemeExamCandidateMapper, PerfSchemeExamCandidate> {

    /**
     * 根据绩效方案获取被考核人列表
     *
     * @param schemeIds 绩效方案id集合
     */
    public List<PerfSchemeExamCandidate> listBySchemeIds(List<Long> schemeIds) {
        if (CollUtil.isEmpty(schemeIds)) {
            return Lists.newArrayList();
        }

        return baseMapper.selectBySchemeIdsIgnoreUser(schemeIds);
    }
}
