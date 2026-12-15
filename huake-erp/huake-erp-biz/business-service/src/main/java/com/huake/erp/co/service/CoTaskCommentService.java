package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskCommentMapper;
import com.huake.erp.co.entity.CoTaskComment;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 任务评论表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoTaskCommentService extends ServiceImpl<CoTaskCommentMapper, CoTaskComment> {


    public void saveAll(List<CoTaskComment> coTaskComments) {
        baseMapper.saveAll(coTaskComments);
    }

    public void deleteByTaskIds(List<Long> taskIds) {
        baseMapper.deleteByTaskIds(taskIds);
    }

    public Long selectCommentCountByTaskId(Long taskId) {
       return baseMapper.selectCommentCountByTaskId(taskId);
    }
}
