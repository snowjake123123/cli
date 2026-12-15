package com.huake.erp.hr.service.recruit;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.RecruitTalentResumeRelationMapper;
import com.huake.erp.hr.entity.recruit.RecruitTalentResumeRelation;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Service
public class RecruitTalentResumeRelationService extends ServiceImpl<RecruitTalentResumeRelationMapper, RecruitTalentResumeRelation> {

    public List<RecruitTalentFileRelationPageVo> listRelationResumeByTalentId(Long id, RecruitTalentFileRelationReqVo reqVo) {
        return baseMapper.listRelationResumeByTalentId(id, reqVo);
    }
}
