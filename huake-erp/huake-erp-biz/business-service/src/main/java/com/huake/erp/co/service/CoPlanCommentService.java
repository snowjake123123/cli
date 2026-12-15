package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoPlanCommentMapper;
import com.huake.erp.co.entity.CoPlanComment;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 计划评论表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoPlanCommentService extends ServiceImpl<CoPlanCommentMapper, CoPlanComment> {

    public void saveAll(List<CoPlanComment> coPlanComments) {
        baseMapper.saveAll(coPlanComments);
    }

    public void deleteByPlanIds(List<Long> planIds) {
        baseMapper.deleteByPlanIds(planIds);
    }

    public Long selectCommentCountByPlanId(Long planId) {
        return baseMapper.selectCommentCountByPlanId(planId);
    }
}
