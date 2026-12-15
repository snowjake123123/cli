package com.huake.erp.hr.service.recruit;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.RecruitTalentLabelRelationMapper;
import com.huake.erp.hr.entity.recruit.RecruitTalentLabelRelation;
import com.huake.erp.hr.vo.resp.recruit.RecruitLabelRespVo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Service
public class RecruitTalentLabelRelationService extends ServiceImpl<RecruitTalentLabelRelationMapper, RecruitTalentLabelRelation> {

    /**
     * 根据人才档案id查询对应档案标签
     *
     * @param talentIds 人才档案id
     * @return 标签信息
     */
    public Map<Long, List<RecruitLabelRespVo>> getLabelByTalentIds(List<Long> talentIds) {
        List<RecruitLabelRespVo> labels = baseMapper.getLabelByTalentIds(talentIds);
        return labels.stream().collect(Collectors.groupingBy(RecruitLabelRespVo::getId));
    }

    public List<RecruitLabelRespVo> getLabelByTalentId(Long id) {
        return baseMapper.getLabelByTalentId(id);
    }
}
