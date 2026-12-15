package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskCommentUserMapper;
import com.huake.erp.co.entity.CoTaskCommentUser;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 评论动态关联人员表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoTaskCommentUserService extends ServiceImpl<CoTaskCommentUserMapper, CoTaskCommentUser> {
    public void saveAll(List<CoTaskCommentUser> coTaskCommentUsers) {
        this.baseMapper.saveAll(coTaskCommentUsers);
    }
}
