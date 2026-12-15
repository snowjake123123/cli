package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeLevelPostMapper;
import com.huake.erp.hr.entity.HrGradeLevelPost;
import com.huake.erp.hr.vo.resp.HrGradeLevelDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelPostRespVo;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 职级-岗位关联服务
 *
 * @author lwk
 * @since 2026-05-29
 */
@Service
public class HrGradeLevelPostService extends ServiceImpl<HrGradeLevelPostMapper, HrGradeLevelPost> {

    /**
     * 绑定岗位到职级
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> bindPostToLevel(Long levelId, List<Long> postIds) {
        if (levelId == null || CollUtil.isEmpty(postIds)) {
            return BaseResult.ofSuccess(true);
        }

        Long tenantId = SecurityUtil.getUser().getTenantId();

        // 2. 批量建立新的绑定关系
        for (Long postId : postIds) {
            HrGradeLevelPost mapping = new HrGradeLevelPost();
            mapping.setLevelId(levelId);
            mapping.setPostId(postId);
            mapping.setTenantId(tenantId);
            save(mapping);
        }

        return BaseResult.ofSuccess(true);
    }

    /**
     * 根据职级ID查询所绑定的岗位
     *
     * @param ids 职级ID集合
     */
    public List<HrGradeLevelPostRespVo> selectPostsByLevelId(List<Long> ids) {
        return baseMapper.selectPostsByLevelId(ids);
    }
    /**
     * 根据职级ID查询所绑定的岗位
     *
     * @param ids 职级ID集合
     */
    public List<HrGradeLevelPostRespVo> selectPostsAndStandardByLevelId(List<Long> ids) {
        return baseMapper.selectPostsAndStandardByLevelId(ids);
    }

    /**
     * 根据岗位ID查询关联的职级信息列表
     *
     * @param postId 岗位ID
     * @return 职级信息列表
     */
    public List<HrGradeLevelDetailRespVo> selectLevelsByPostId(Long postId) {
        return baseMapper.selectLevelsByPostId(postId);
    }

    /**
     * 查询标准库关联的职级列表
     *
     * @return 职级信息列表
     */
    public List<HrGradeLevelDetailRespVo> getLibRelationLevels() {
        return baseMapper.getLibRelationLevels();
    }
}
